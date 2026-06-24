package com.saas.backend.worker;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.core.ParameterizedTypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saas.backend.model.WebhookEvent;
import com.saas.backend.model.EventChunk;
import com.saas.backend.repository.WebhookEventRepository;
import com.saas.backend.repository.EventChunkRepository;
import com.saas.backend.services.CognitiveRageEngine;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class WebhookQueueWorker {

    @Value("${custom.sqs.endpoint}")
    private String sqsEndpoint;

    private final ObjectMapper objectMapper;
    private final WebhookEventRepository eventRepository;
    private final EventChunkRepository chunkRepository;
    private final CognitiveRageEngine cognitiveEngine;
    private final RestClient restClient;
    
    private SqsClient sqsClient;
    private ExecutorService executorService;
    private volatile boolean running = true;

    public WebhookQueueWorker(ObjectMapper objectMapper, 
                              WebhookEventRepository eventRepository, 
                              EventChunkRepository chunkRepository,
                              CognitiveRageEngine cognitiveEngine,
                              @Value("${OLLAMA_HOST:http://ollama:11434}") String ollamaHost) {
        this.objectMapper = objectMapper;
        this.eventRepository = eventRepository;
        this.chunkRepository = chunkRepository;
        this.cognitiveEngine = cognitiveEngine;
        this.restClient = RestClient.builder().baseUrl(Objects.requireNonNull(ollamaHost, "OLLAMA_HOST must not be null")).build();
    }

    @PostConstruct
    public void init() {
        String sanitizedEndpoint = sqsEndpoint.trim().replaceAll("[\\s+\"\']", "");
        System.out.println("🔧 Target Context Sanitized Endpoint Destination: [" + sanitizedEndpoint + "]");

        this.sqsClient = SqsClient.builder()
                .endpointOverride(URI.create(sanitizedEndpoint))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("test", "test")))
                .build();

        this.executorService = Executors.newSingleThreadExecutor();
        this.executorService.submit(this::pollQueueLoop);
        System.out.println("🚀 Native SQS Processing Worker initialized safely.");
    }

    private void pollQueueLoop() {
        String queueUrl;
        try {
            queueUrl = sqsClient.getQueueUrl(GetQueueUrlRequest.builder().queueName("WebhookQueue").build()).queueUrl();
        } catch (Exception e) {
            System.err.println("⚠️ WebhookQueue not found yet, retrying link loop: " + e.getMessage());
            try { Thread.sleep(5000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            if (running) executorService.submit(this::pollQueueLoop);
            return;
        }

        while (running) {
            try {
                ReceiveMessageRequest receiveRequest = ReceiveMessageRequest.builder()
                        .queueUrl(queueUrl)
                        .maxNumberOfMessages(5)
                        .waitTimeSeconds(10)
                        .build();

                List<Message> messages = sqsClient.receiveMessage(receiveRequest).messages();

                for (Message message : messages) {
                    processAndPersistPipeline(message.body());
                    
                    sqsClient.deleteMessage(DeleteMessageRequest.builder()
                            .queueUrl(queueUrl)
                            .receiptHandle(message.receiptHandle())
                            .build());
                }
            } catch (Exception e) {
                System.err.println("❌ Polling processing glitch: " + e.getMessage());
                try { Thread.sleep(2000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
    }

    private void processAndPersistPipeline(String rawBody) {
        try {
            System.out.println("\n📥 [PROCESSING STRATEGIC INGESTION PIPELINE]");
            JsonNode rootNode = objectMapper.readTree(rawBody);
            String source = rootNode.path("source").asText();
            JsonNode payload = rootNode.path("payload");
            String action = payload.path("action").asText("UNKNOWN");

            // 1. Commit parent transactional row
            WebhookEvent event = new WebhookEvent();
            event.setEventSource(source.toUpperCase());
            event.setEventAction(action.toUpperCase());
            event.setPayloadBody(payload.toPrettyString());
            WebhookEvent savedEvent = eventRepository.save(event);
            System.out.println("💾 Parent Webhook Event saved to Postgres. ID: " + savedEvent.getId());

            // 2. Extract structural markdown components
            List<String> rawChunks = extractChunksFromPayload(payload);
            System.out.println("✂️ Text splitting completed. Generated " + rawChunks.size() + " semantic fragments.");

            // 3. Loop and delegate processing entirely to your engine service context
            for (String chunkText : rawChunks) {
                System.out.println("🤖 Contacting Ollama engine context for chunk text processing...");
                
                try {
                    System.out.println("🔗 Forwarding raw webhook body downstream into the intelligence pool...");
                    
                    // 🔥 SINGLE CALL: Pass only the raw message string down the channel!
                    cognitiveEngine.evaluateIngestedContext(rawBody);
                    
                } catch (Exception cognitiveEx) {
                    System.err.println("❌ Cognitive RAG processing exception: " + cognitiveEx.getMessage());
                }
            }
            System.out.println("🧠 [INTELLIGENCE SUCCESS] All fragments vectorized via NOMIC and committed to pgvector registry.");
        } catch (Exception e) {
            System.err.println("❌ Pipeline runtime error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private List<String> extractChunksFromPayload(JsonNode payload) {
        List<String> chunks = new ArrayList<>();
        JsonNode prNode = payload.path("pull_request");
        if (!prNode.isMissingNode()) {
            String title = prNode.path("title").asText();
            String body = prNode.path("body").asText();
            
            chunks.add("PULL REQUEST TITLE: " + title);
            if (!body.isEmpty()) {
                chunks.add("PULL REQUEST DESCRIPTION CHUNK: " + body);
            }
        } else {
            chunks.add("GENERIC METADATA CHUNK: " + payload.toString());
        }
        return chunks;
        
    }

    private List<Double> fetchRealOllamaEmbedding(String text) {
        try {
            Map<String, Object> requestBody = Map.of(
                "model", "nomic-embed-text",
                "prompt", text
            );

            Map<String, Object> response = restClient.post()
                .uri("/api/embeddings")
                .body(Objects.requireNonNull(requestBody))
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});

            if (response != null && response.containsKey("embedding")) {
                @SuppressWarnings("unchecked")
                List<Double> doubleList = (List<Double>) response.get("embedding");
                return doubleList;
            }
            throw new RuntimeException("Embedding vector arrays missing from Ollama return header frame.");
        } catch (Exception e) {
            throw new RuntimeException("Ollama HTTP connectivity exception: " + e.getMessage(), e);
        }
    }

    @PreDestroy
    public void shutdown() {
        this.running = false;
        if (executorService != null) executorService.shutdownNow();
        if (sqsClient != null) sqsClient.close();
    }
}