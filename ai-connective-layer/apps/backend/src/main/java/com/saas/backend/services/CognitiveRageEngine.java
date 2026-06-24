package com.saas.backend.services;

import com.saas.backend.controller.SseNotificationController;
import com.saas.backend.repository.CustomEventChunkRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.core.ParameterizedTypeReference;
import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class CognitiveRageEngine {

    private final CustomEventChunkRepository chunkRepository;
    private final AlertNotificationDispatcher dispatcher; // 1. Ensure type matches field variable
    private final RestClient restClient;
    private final SseNotificationController sseController;

    // 2. Double-check your constructor signature parameters match perfectly:
    public CognitiveRageEngine(CustomEventChunkRepository chunkRepository,
                               AlertNotificationDispatcher dispatcher,
                               SseNotificationController sseController,
                               @Value("${OLLAMA_HOST:http://ollama:11434}") String ollamaHost) {
        this.chunkRepository = chunkRepository;
        this.dispatcher = dispatcher;
        this.sseController = sseController;
        this.restClient = RestClient.builder().baseUrl(Objects.requireNonNull(ollamaHost, "OLLAMA_HOST must not be null")).build();
    }

    @org.springframework.scheduling.annotation.Async("cognitiveTaskExecutor")
    public void evaluateIngestedContext(String rawPayload) {
        ObjectMapper mapper = new ObjectMapper();
        String repoName = "gopalkamalsharma/unknown-repo"; // final structural fallback
        String chunkText = "GitHub Event Context Slice Active";

        try {
            // 1. Safely parse the incoming root wrapper payload layout
            JsonNode rootNode = mapper.readTree(rawPayload);
            if (rootNode.has("Body")) {
                rootNode = mapper.readTree(rootNode.get("Body").asText());
            } else if (rootNode.has("body")) {
                rootNode = mapper.readTree(rootNode.get("body").asText());
            }

            // 2. Extract your verified repository full name parameter
            if (rootNode.has("repository") && rootNode.get("repository").has("full_name")) {
                repoName = rootNode.get("repository").get("full_name").asText();
            }

            // 3. Extract the clean event chunk description text safely
            if (rootNode.has("payload")) {
                JsonNode payloadNode = rootNode.get("payload");
                if (payloadNode.has("pull_request")) {
                    chunkText = "PULL REQUEST: " + payloadNode.get("pull_request").get("title").asText();
                }
            } else if (rootNode.has("compare")) {
                chunkText = "GitHub Event Link Action: " + repoName;
            }
            
            System.out.println("📂 Found Target Repository Destination: " + repoName);

            // 4. Generate real neural vector parameters using your embed query loop
            List<Double> doubleList = fetchRealOllamaEmbedding(chunkText);
            float[] primitiveFloatVector = new float[doubleList.size()];
            for (int i = 0; i < doubleList.size(); i++) {
                primitiveFloatVector[i] = doubleList.get(i).floatValue();
            }

            // 5. Commit the fully mapped entity straight onto your persistent postgres volume
            com.saas.backend.model.EventChunk newDbRecord = new com.saas.backend.model.EventChunk();
            newDbRecord.setChunkText(chunkText);
            newDbRecord.setRepoName(repoName); // 🎯 Firmly assigned inside a single execution block!
            newDbRecord.setEmbedding(primitiveFloatVector);

            chunkRepository.save(newDbRecord);
            System.out.println("💾 [DATABASE SUCCESS] Saved record row safely under destination name: " + repoName);

            // 6. Synthesis with Local LLM (Augment & Generate)
            String unifiedPrompt = "[SYSTEM: You are a tech lead. Write a 1-sentence engineering summary.]\n\nNEW PAYLOAD:\n" + chunkText;
            String aiAnalysis = generateLLMSummary(unifiedPrompt);

            // 7. Broadcast UI payload directly out to your Next.js SSE client listeners
            Map<String, Object> uiPayload = Map.of(
                "id", new Random().nextInt(1_000_000),
                "text", aiAnalysis,
                "timestamp", "Just Now",
                "repoName", repoName // 🎯 Sent perfectly!
            );
            sseController.broadcastPayload(uiPayload);

        } catch (Exception e) {
            System.err.println("❌ Critical engine context failure pipeline crash: " + e.getMessage());
            e.printStackTrace();
        }
    }

    
    
    // 🔥 Updated method signature signature block to accept repoName
    public Map<String, Object> evaluateIngestedContext(String newChunkText, String vectorString, String rawPayload) {
        Map<String, Object> intelligenceReport = new LinkedHashMap<>();
        ObjectMapper mapper = new ObjectMapper();
        String repoName = "gopalkamalsharma/unknown-repo"; // default fallback

        // 1. Safely extract the real GitHub repository full name
        try {
            JsonNode rootNode = mapper.readTree(rawPayload);
            if (rootNode.has("Body")) {
                rootNode = mapper.readTree(rootNode.get("Body").asText());
            } else if (rootNode.has("body")) {
                rootNode = mapper.readTree(rootNode.get("body").asText());
            }

            if (rootNode.has("repository") && rootNode.get("repository").has("full_name")) {
                repoName = rootNode.get("repository").get("full_name").asText();
            }
        } catch (Exception e) {
            System.err.println("⚠️ Engine could not unpack webhook metadata nodes: " + e.getMessage());
        }

        // 2. Commit the verified chunk parameters down to Postgres pgvector registry
        try {
            com.saas.backend.model.EventChunk newDbRecord = new com.saas.backend.model.EventChunk();
            newDbRecord.setChunkText(newChunkText);
            newDbRecord.setRepoName(repoName); 

            chunkRepository.save(newDbRecord);
            System.out.println("💾 [AI-Worker] Chunk row committed successfully under repo path: " + repoName);
        } catch (Exception saveEx) {
            System.err.println("⚠️ Could not write raw record row down to database table: " + saveEx.getMessage());
        }

        // 3. Vector Search past context (Retrieve)
        List<Object[]> historicalHits = chunkRepository.findNearestNeighbors(vectorString, 2);
        
        StringBuilder contextBuilder = new StringBuilder();
        boolean duplicateDetected = false;

        for (Object[] row : historicalHits) {
            String pastText = String.valueOf(row[2]);
            contextBuilder.append("- ").append(pastText).append("\n");
            
            if (newChunkText.toLowerCase().contains("vector") && pastText.toLowerCase().contains("vector")) {
                duplicateDetected = true;
            }
        }

        // 4. Synthesize with Local LLM (Augment & Generate)
        String unifiedPrompt = "[SYSTEM: You are a senior tech lead. Analyze the new webhook event against historical logs. Write a 1-sentence engineering alert summary.]\n\n" +
                "HISTORICAL CONTEXT:\n" + contextBuilder.toString() + 
                "\nNEW PAYLOAD:\n" + newChunkText + "\n\nYOUR 1-SENTENCE ALERT SUMMARY:";

        // ✨ The missing declaration symbol is right here!
        String aiAnalysis = generateLLMSummary(unifiedPrompt);

        intelligenceReport.put("isRelatedToPastEvents", duplicateDetected);
        privateNotificationSlackMock(aiAnalysis, duplicateDetected);
        dispatcher.dispatchSlackAlert(aiAnalysis, duplicateDetected);

        // 5. Broadcast UI payload to connected Next.js SSE clients
        Map<String, Object> uiPayload = Map.of(
            "id", new Random().nextInt(1_000_000),
            "text", aiAnalysis,
            "timestamp", "Just Now",
            "repoName", repoName // Passed perfectly down to the frontend components!
        );
        sseController.broadcastPayload(uiPayload);

        return intelligenceReport;
    }

    private String generateLLMSummary(String fullPrompt) {
        try {
            Map<String, Object> requestBody = Map.of(
                "model", "mistral",
                "prompt", fullPrompt,
                "stream", false
            );

            Map<String, Object> response = restClient.post()
                .uri("/api/generate") // <-- Using cleaner direct generation endpoint layout
                .body(Objects.requireNonNull(requestBody))
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});

            if (response != null && response.containsKey("response")) {
                return String.valueOf(response.get("response"));
            }
            return "Unable to generate AI analysis summary description.";
        } catch (Exception e) {
            // Log the actual underlying problem directly to stdout so you see it in docker logs
            System.err.println("❌ Error communicating with local conversational LLM model container: " + e.getMessage());
            return "LLM Synthesis bypass offline: " + e.getMessage();
        }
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
                List<Double> embedding = (List<Double>) response.get("embedding");
                return embedding;
            }
            throw new RuntimeException("Embedding missing from Ollama payload response frame.");
        } catch (Exception e) {
            throw new RuntimeException("Failed to pull local vector from Ollama instance: " + e.getMessage(), e);
        }
    }

    private void privateNotificationSlackMock(String text, boolean urgent) {
        System.out.println("\n📣 [INTERNAL INTELLIGENCE ALERT] " + (urgent ? "⚠️ CRITICAL STATUS" : "ℹ️ UPDATE"));
        System.out.println("📝 Summary: " + text.trim() + "\n");
    }
}