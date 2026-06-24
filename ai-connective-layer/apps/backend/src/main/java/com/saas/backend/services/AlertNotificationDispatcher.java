package com.saas.backend.services;

import org.springframework.beans.factory.annotation.Value;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.Map;

@Service
public class AlertNotificationDispatcher {

    private final RestClient restClient;
    
    @Value("${NOTIFICATION_WEBHOOK_URL:}")
    private String webhookUrl;

    public AlertNotificationDispatcher() {
        this.restClient = RestClient.builder().build();
    }

    public void dispatchSlackAlert(String summaryText, boolean isCritical) {
        if (webhookUrl == null || webhookUrl.isBlank()) {
            System.out.println("ℹ️ Dispatcher: No outbound notification webhook configured. Skipping network request.");
            return;
        }

        try {
            String emoji = isCritical ? "🚨 *CRITICAL PRODUCTION ALERT* 🚨" : "ℹ️ *REPOSITORY SYSTEM UPDATE*";
            Map<String, Object> slackPayload = Map.of(
                "text", emoji + "\n\n" + summaryText
            );

            restClient.post()
                .uri(Objects.requireNonNull(webhookUrl, "NOTIFICATION_WEBHOOK_URL must not be null"))
                .body(Objects.requireNonNull(slackPayload))
                .retrieve()
                .toBodilessEntity();
                
            System.out.println("🚀 Outbound notification successfully dispatched down the network link matrix.");
        } catch (Exception e) {
            System.err.println("❌ Failed to broadcast outbound alert framework payload: " + e.getMessage());
        }
    }
}