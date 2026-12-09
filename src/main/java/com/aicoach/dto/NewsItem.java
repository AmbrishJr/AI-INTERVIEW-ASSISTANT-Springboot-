package com.aicoach.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record NewsItem(
        String id,
        String title,
        String url,
        String summary,
        String publishedAt,
        String source,
        String category,
        List<String> tags,
        Integer score) {
}
