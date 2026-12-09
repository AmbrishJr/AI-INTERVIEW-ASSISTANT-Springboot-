package com.aicoach.dto;

import java.util.List;

public record NewsResponse(
        String source,
        List<NewsItem> news,
        int total,
        boolean hasMore) {
}
