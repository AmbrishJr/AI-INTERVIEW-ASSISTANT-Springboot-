package com.aicoach.service;

import com.aicoach.config.AiConfig.AiAvailability;
import com.aicoach.exception.AiInvalidResponseException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NewsSummaryService {

    private static final Logger log = LoggerFactory.getLogger(NewsSummaryService.class);

    private final AiAvailability aiAvailability;
    private final GroqChatClient groqChatClient;
    private final PromptLoader promptLoader;
    private final AiJsonParser aiJsonParser;
    private final ObjectMapper objectMapper;

    public NewsSummaryService(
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

    public JsonNode summarize(String content) {
        aiAvailability.requireConfigured();
        String reply;
        try {
            reply = groqChatClient.complete(
                    promptLoader.load("news-summarize.txt"),
                    "Summarize this news article: " + content,
                    400,
                    0.3);
        } catch (RuntimeException ex) {
            log.error("Error summarizing news", ex);
            String excerpt = content.substring(0, Math.min(300, content.length())) + "...";
            return fallback(excerpt, "Summarization failed");
        }

        try {
            return aiJsonParser.parse(reply == null || reply.isBlank() ? "{}" : reply);
        } catch (AiInvalidResponseException ex) {
            return fallback("Unable to summarize this excerpt.", "Unable to extract structured information");
        }
    }

    private ObjectNode fallback(String summary, String impact) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("source", "fallback");
        node.put("summary", summary);
        node.set("keyPoints", objectMapper.valueToTree(List.of()));
        node.set("techStack", objectMapper.valueToTree(List.of()));
        node.put("impact", impact);
        return node;
    }
}
