package com.aicoach.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnalyticsExplainRequest(
        @NotBlank(message = "Chart type is required")
        @Size(max = 100, message = "Chart type must be at most 100 characters")
        String chartType,
        @ValidAnalyticsData JsonNode data,
        @Size(max = 2000, message = "Question must be at most 2000 characters")
        String question) {
}
