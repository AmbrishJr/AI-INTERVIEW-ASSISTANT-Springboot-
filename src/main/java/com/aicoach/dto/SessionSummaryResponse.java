package com.aicoach.dto;

public record SessionSummaryResponse(
        String timeframe,
        long count,
        long completedCount,
        long totalMinutes,
        Integer avgEyeContactPct,
        Integer avgWpm) {
}
