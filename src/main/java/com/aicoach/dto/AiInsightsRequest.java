package com.aicoach.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record AiInsightsRequest(
        @NotNull(message = "Type is required")
        @Pattern(regexp = "trend|summary|recommendation|prediction|anomaly", message = "Invalid insight type")
        String type,
        @ValidAnalyticsData JsonNode data,
        @Size(max = 2000, message = "Context must be at most 2000 characters")
        String context,
        @Size(max = 80, message = "Timeframe must be at most 80 characters")
        String timeframe,
        Map<String, Object> preferences) {
}
