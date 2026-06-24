package com.saas.backend.controller;

import com.saas.backend.repository.CustomEventChunkRepository;
import com.saas.backend.services.CognitiveRageEngine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import java.util.*;

@RestController
@RequestMapping("/api/intelligence")
@CrossOrigin(origins = "*", allowedHeaders = "*") // Allows seamless cross-origin fetching from your Next.js port
public class IntelligenceController {

    private final CustomEventChunkRepository chunkRepository;
    private final CognitiveRageEngine rageEngine;
    private final RestClient restClient;

    @Value("${NOTIFICATION_WEBHOOK_URL:}")
    private String currentWebhookUrl;

    public IntelligenceController(CustomEventChunkRepository chunkRepository, 
                                  CognitiveRageEngine rageEngine,
                                  @Value("${OLLAMA_HOST:http://ollama:11434}") String ollamaHost) {
        this.chunkRepository = chunkRepository;
        this.rageEngine = rageEngine;
        this.restClient = RestClient.builder()
                .baseUrl(Objects.requireNonNull(ollamaHost, "OLLAMA_HOST must not be null"))
                .build();
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleIncomingWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Github-Event", defaultValue = "pull_request") String githubEvent) {
        
        if ("ping".equalsIgnoreCase(githubEvent)) {
            System.out.println("🛰️ GitHub Handshake Matrix Verified: Received system configuration validation ping.");
            return ResponseEntity.ok("Handshake Lifecycle Active.");
        }

        System.out.println("📥 Live Event payload captured: [" + githubEvent + "]. Processing event pipeline...");
        
        try {
            rageEngine.evaluateIngestedContext(rawPayload); 
        } catch (Exception e) {
            System.err.println("❌ Failed to hand off payload to async engine: " + e.getMessage());
        }
        
        return ResponseEntity.accepted().body("Payload accepted into system processing streams.");
    }

    @GetMapping("/search")
    public List<Map<String, Object>> semanticSearch(@RequestParam("query") String query, 
                                                    @RequestParam(value = "limit", defaultValue = "3") int limit) {
        List<Double> embeddingResponse = fetchRealOllamaEmbedding(query);
        String vectorString = embeddingResponse.toString().replace(" ", "");
        List<Object[]> rows = chunkRepository.findNearestNeighbors(vectorString, limit);

        List<Map<String, Object>> response = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("chunkId", ((Number) row[0]).longValue());
            map.put("parentEventId", ((Number) row[1]).longValue());
            map.put("matchedContextText", String.valueOf(row[2]));
            response.add(map);
        }
        return response;
    }

    @GetMapping("/dashboard/summary")
    public Map<String, Object> getDashboardSummary() {
        long totalRepos = 0;
        List<Map<String, Object>> repoList = new ArrayList<>();

        try {
            totalRepos = chunkRepository.countDistinctRepoName();
            List<Object[]> groupedData = chunkRepository.countChunksGroupedByRepo();

            if (groupedData != null) {
                for (Object[] row : groupedData) {
                    Map<String, Object> repoMap = new HashMap<>();
                    repoMap.put("name", row[0] != null ? String.valueOf(row[0]) : "unknown");
                    repoMap.put("chunkCount", row[1] != null ? ((Number) row[1]).longValue() : 0L);
                    repoList.add(repoMap);
                }
            }
        } catch (Exception e) {
            System.err.println("⚠️ Summary aggregation bypassed: " + e.getMessage());
        }

        Map<String, Object> response = new HashMap<>();
        response.put("totalRepos", totalRepos);
        response.put("repositories", repoList);
        return response;
    }

    @GetMapping("/dashboard/stream")
    public Map<String, Object> getDashboardStats() {
        long totalEvents = chunkRepository.count();
        List<Map<String, Object>> liveFeed = new ArrayList<>();

        try {
            List<Object[]> chunks = chunkRepository.findDashboardSlice();
            if (chunks != null) {
                for (Object[] row : chunks) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("id", ((Number) row[0]).longValue());
                    String txt = row[1] != null ? String.valueOf(row[1]) : "Empty fragment.";
                    item.put("text", txt.length() > 120 ? txt.substring(0, 120) + "..." : txt);
                    item.put("timestamp", row[2] != null ? row[2].toString() : "Recent");
                    
                    // 🚀 FIXED: Pull repo_name from index 3 and send it over the wire
                    String extractedRepo = (row.length > 3 && row[3] != null) ? String.valueOf(row[3]) : "gopalkamalsharma/unknown-repo";
                    item.put("repoName", extractedRepo);

                    liveFeed.add(item);
                }
            }
        } catch (Exception queryEx) {
            System.err.println("⚠️ Scanning fallback loop applied: " + queryEx.getMessage());
            liveFeed.add(Map.of("id", 0L, "text", "Database initializing pipeline context...", "timestamp", "Now", "repoName", "unknown"));
        }

        Map<String, Object> response = new HashMap<>();
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("totalVectorChunksProcessed", totalEvents);
        metrics.put("connectedModels", List.of("nomic-embed-text", "mistral"));
        metrics.put("outboundWebhookActive", (currentWebhookUrl != null && !currentWebhookUrl.isBlank()));

        response.put("metrics", metrics);
        response.put("feed", liveFeed);

        return response;
    }

    private List<Double> fetchRealOllamaEmbedding(String text) {
        try {
            Map<String, Object> requestBody = Map.of("model", "nomic-embed-text", "prompt", text);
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
}
