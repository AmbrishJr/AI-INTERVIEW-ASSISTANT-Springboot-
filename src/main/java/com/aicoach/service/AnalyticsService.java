package com.aicoach.service;

import com.aicoach.config.AiConfig.AiAvailability;
import com.aicoach.exception.AiCallFailedException;
import com.aicoach.exception.AiInvalidResponseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsService.class);
    private static final Set<String> VALID_INSIGHT_TYPES = Set.of("trend", "anomaly", "achievement", "warning");
    private static final Set<String> VALID_IMPACTS = Set.of("high", "medium", "low");

    private final AiAvailability aiAvailability;
    private final GroqChatClient groqChatClient;
    private final PromptLoader promptLoader;
    private final AiJsonParser aiJsonParser;
    private final ObjectMapper objectMapper;

    public AnalyticsService(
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

    public JsonNode generateInsights(JsonNode data, String type, String timeframe) {
        aiAvailability.requireConfigured();
        String period = (timeframe == null || timeframe.isBlank()) ? "recent period" : timeframe;
        String userPrompt = "Analyze this analytics data for " + type + " insights over " + period + ": " + toJson(data);

        String reply;
        try {
            reply = groqChatClient.complete(
                    promptLoader.load("analytics-insights.txt"),
                    userPrompt,
                    800,
                    0.4);
        } catch (RuntimeException ex) {
            log.error("Analytics insights call failed", ex);
            throw new AiCallFailedException("Failed to generate insights. Please try again later.", ex);
        }

        try {
            JsonNode parsed = aiJsonParser.parse(reply == null || reply.isBlank() ? "{}" : reply);
            validateInsightsResponse(parsed);
            return parsed;
        } catch (AiInvalidResponseException ex) {
            throw new AiInvalidResponseException(
                    "The AI service returned an invalid response. Please try again.", ex);
        }
    }

    public JsonNode explainChart(String chartType, JsonNode data, String question) {
        aiAvailability.requireConfigured();
        String questionSuffix = (question == null || question.isBlank()) ? "" : "User question: " + question;
        String userPrompt = "Explain this " + chartType + " chart: " + toJson(data) + ". " + questionSuffix;

        String reply;
        try {
            reply = groqChatClient.complete(
                    promptLoader.load("analytics-explain.txt"),
                    userPrompt,
                    400,
                    0.3);
        } catch (RuntimeException ex) {
            log.error("Chart explanation call failed", ex);
            throw new AiCallFailedException("Failed to explain chart. Please try again later.", ex);
        }

        try {
            JsonNode parsed = aiJsonParser.parse(reply == null || reply.isBlank() ? "{}" : reply);
            validateExplainResponse(parsed);
            return parsed;
        } catch (AiInvalidResponseException ex) {
            throw new AiInvalidResponseException(
                    "The AI service returned an invalid explanation. Please try again.", ex);
        }
    }

    private void validateInsightsResponse(JsonNode root) {
        if (!root.isObject() || !root.has("insights") || !root.get("insights").isArray()) {
            throw new AiInvalidResponseException("Missing insights array");
        }
        JsonNode insights = root.get("insights");
        if (insights.size() > 20) {
            throw new AiInvalidResponseException("Too many insights");
        }
        for (JsonNode item : insights) {
            if (!item.isObject()
                    || !isEnumText(item.get("type"), VALID_INSIGHT_TYPES)
                    || !isNonNullText(item.get("title"))
                    || !isNonNullText(item.get("description"))
                    || !isEnumText(item.get("impact"), VALID_IMPACTS)
                    || !item.has("actionable") || !item.get("actionable").isBoolean()) {
                throw new AiInvalidResponseException("Invalid insight item");
            }
            if (item.has("recommendation") && !item.get("recommendation").isNull()
                    && !item.get("recommendation").isTextual()) {
                throw new AiInvalidResponseException("Invalid recommendation field");
            }
        }
    }

    private void validateExplainResponse(JsonNode root) {
        if (!root.isObject() || !root.has("explanation") || !root.get("explanation").isTextual()
                || root.get("explanation").asText().isEmpty()) {
            throw new AiInvalidResponseException("Missing explanation");
        }
        if (root.has("nextSteps") && !root.get("nextSteps").isNull() && !root.get("nextSteps").isTextual()) {
            throw new AiInvalidResponseException("Invalid nextSteps");
        }
    }

    private boolean isEnumText(JsonNode node, Set<String> allowed) {
        return node != null && node.isTextual() && allowed.contains(node.asText());
    }

    private boolean isNonNullText(JsonNode node) {
        return node != null && node.isTextual();
    }

    private String toJson(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }
}
