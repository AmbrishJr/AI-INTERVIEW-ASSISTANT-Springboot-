package com.aicoach.dto;

import java.util.List;

public record ProductPulseResponse(
        Object kpis,
        List<Object> insights,
        String source,
        String lastUpdated) {
}
