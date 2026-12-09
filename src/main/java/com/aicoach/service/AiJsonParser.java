package com.aicoach.service;

import com.aicoach.exception.AiInvalidResponseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Parses JSON from a model reply, tolerating markdown code fences or surrounding prose.
 */
@Component
public class AiJsonParser {

    private static final Pattern LEADING_FENCE = Pattern.compile("^\\s*```(?:json)?\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern TRAILING_FENCE = Pattern.compile("\\s*```\\s*$");

    private final ObjectMapper objectMapper;

    public AiJsonParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode parse(String reply) {
        if (reply == null || reply.isBlank()) {
            throw new AiInvalidResponseException("Empty AI reply");
        }
        String unfenced = TRAILING_FENCE.matcher(LEADING_FENCE.matcher(reply).replaceFirst("")).replaceFirst("");
        try {
            return objectMapper.readTree(unfenced);
        } catch (JsonProcessingException ignored) {
            int start = unfenced.indexOf('{');
            int end = unfenced.lastIndexOf('}');
            if (start == -1 || end <= start) {
                throw new AiInvalidResponseException("No JSON object in AI reply");
            }
            try {
                return objectMapper.readTree(unfenced.substring(start, end + 1));
            } catch (JsonProcessingException ex) {
                throw new AiInvalidResponseException("Invalid JSON object in AI reply", ex);
            }
        }
    }
}
