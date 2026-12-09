package com.aicoach.service;

import com.aicoach.config.AiConfig.AiAvailability;
import com.aicoach.dto.AiInsightsRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AiInsightsService {

    private static final Logger log = LoggerFactory.getLogger(AiInsightsService.class);
    private static final long CACHE_TTL_MS = Duration.ofMinutes(5).toMillis();

    private final AiAvailability aiAvailability;
    private final GroqChatClient groqChatClient;
    private final PromptLoader promptLoader;
    private final AiJsonParser aiJsonParser;
    private final ObjectMapper objectMapper;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public AiInsightsService(
            AiAvailability aiAvailability,
            GroqChatClient groqChatClient,
            PromptLoader promptLoader,
            AiJsonParser aiJsonParser,
            ObjectMapper objectMapper) {
        this.aiAvailability = aiAvailability;
        this.groqChatClient = groqChatClient;
        this.promptLoader = promptLoader;
        this.aiJsonParser = aiJsonParser;
        this.objectMapper = objectMapper;
    }

    public JsonNode generateInsights(AiInsightsRequest request) {
        aiAvailability.requireConfigured();

        String cacheKey = sha256Hex(request);
        long now = System.currentTimeMillis();
        CacheEntry cached = cache.get(cacheKey);
        if (cached != null && now < cached.expiresAtMillis()) {
            return cached.data();
        }
        if (cached != null) {
            cache.remove(cacheKey);
        }

        String systemPrompt = promptForType(request.type());
        String userPrompt = userPromptFor(request);

        JsonNode result;
        try {
            String reply = groqChatClient.complete(systemPrompt, userPrompt, 800, 0.3);
            result = aiJsonParser.parse(reply == null || reply.isBlank() ? "{}" : reply);
        } catch (RuntimeException ex) {
            log.error("AI insights call/parse failed, returning fallback", ex);
            result = getFallbackResponse();
        }

        cache.put(cacheKey, new CacheEntry(result, now + CACHE_TTL_MS));
        return result;
    }

    private String promptForType(String type) {
        return switch (type) {
            case "trend" -> promptLoader.load("ai-insights-trend.txt");
            case "summary" -> promptLoader.load("ai-insights-summary.txt");
            case "recommendation" -> promptLoader.load("ai-insights-recommendation.txt");
            case "prediction" -> promptLoader.load("ai-insights-prediction.txt");
            case "anomaly" -> promptLoader.load("ai-insights-anomaly.txt");
            default -> promptLoader.load("ai-insights-general.txt");
        };
    }

    private String userPromptFor(AiInsightsRequest request) {
        String dataJson = toJson(request.data());
        String timeframe = (request.timeframe() == null || request.timeframe().isBlank())
                ? null : request.timeframe();
        String context = (request.context() == null || request.context().isBlank())
                ? null : request.context();

        return switch (request.type()) {
            case "trend" -> "Analyze tech trends in this data for "
                    + (timeframe != null ? timeframe : "recent period")
                    + ": " + dataJson + ". Context: "
                    + (context != null ? context : "General tech intelligence");
            case "summary" -> "Summarize this tech data: " + dataJson + ". Context: "
                    + (context != null ? context : "Tech intelligence summary");
            case "recommendation" -> "Generate recommendations based on: Data: " + dataJson
                    + ", Preferences: " + toJson(request.preferences());
            case "prediction" -> "Generate predictions for "
                    + (timeframe != null ? timeframe : "next week")
                    + " based on: " + dataJson;
            case "anomaly" -> "Detect anomalies in this data: " + dataJson + ". Context: "
                    + (context != null ? context : "Tech platform analytics");
            default -> "Generate insights from: " + dataJson + ". Context: "
                    + (context != null ? context : "Tech intelligence");
        };
    }

    public ObjectNode getFallbackResponse() {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("source", "fallback");

        ArrayNode insights = objectMapper.createArrayNode();
        ObjectNode item = objectMapper.createObjectNode();
        item.put("type", "general");
        item.put("title", "Analysis Limited");
        item.put("description", "Unable to generate detailed insights at this time.");
        item.put("impact", "low");
        item.put("actionable", false);
        item.put("recommendation", "Please try again later.");
        item.put("confidence", 0);
        insights.add(item);

        root.set("insights", insights);
        root.put("summary", "Basic analysis available");
        return root;
    }

    private String sha256Hex(AiInsightsRequest request) {
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(request);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            return HexFormat.of().formatHex(digest);
        } catch (JsonProcessingException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Failed to hash AI insights request", ex);
        }
    }

    private String toJson(Object value) {
        if (value == null) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }

    private record CacheEntry(JsonNode data, long expiresAtMillis) {
    }
}
