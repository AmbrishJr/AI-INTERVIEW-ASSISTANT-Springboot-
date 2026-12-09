package com.aicoach.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AnalyticsInsightsRequest(
        @ValidAnalyticsData JsonNode data,
        @NotNull(message = "Type is required")
        @Pattern(regexp = "general|trend|anomaly|recommendation", message = "Invalid insight type")
        String type,
        @Size(max = 80, message = "Timeframe must be at most 80 characters")
        String timeframe) {
}
