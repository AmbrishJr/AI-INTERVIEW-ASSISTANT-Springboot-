package com.aicoach.service;

import com.aicoach.config.AiConfig.AiAvailability;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Calls Groq's OpenAI-compatible /v1/chat/completions endpoint via RestClient so we can pass
 * {@code reasoning_effort: "low"} for gpt-oss models (without it, reasoning consumes max_tokens).
 */
@Service
public class RestClientGroqChatClient implements GroqChatClient {

    private final RestClient restClient;
    private final AiAvailability aiAvailability;
    private final String model;
    private final String reasoningEffort;
    private final int maxRetries;

    public RestClientGroqChatClient(
            RestClient groqRestClient,
            AiAvailability aiAvailability,
            @Value("${app.ai.model:openai/gpt-oss-20b}") String model,
            @Value("${app.ai.reasoning-effort:low}") String reasoningEffort,
            @Value("${app.ai.max-retries:1}") int maxRetries) {
        this.restClient = groqRestClient;
        this.aiAvailability = aiAvailability;
        this.model = model;
        this.reasoningEffort = reasoningEffort;
        this.maxRetries = Math.max(0, maxRetries);
    }

    @Override
    public String complete(String systemPrompt, String userPrompt, int maxTokens, double temperature) {
        aiAvailability.requireConfigured();

        Map<String, Object> body = Map.of(
                "model", model,
                "reasoning_effort", reasoningEffort,
                "max_tokens", maxTokens,
                "temperature", temperature,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)));

        RuntimeException lastError = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                JsonNode response = restClient.post()
                        .uri("/v1/chat/completions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aiAvailability.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class);

                if (response == null) {
                    return "";
                }
                return response.path("choices").path(0).path("message").path("content").asText("");
            } catch (RestClientException ex) {
                lastError = ex;
            }
        }
        throw lastError != null ? lastError : new IllegalStateException("Groq request failed");
    }
}
