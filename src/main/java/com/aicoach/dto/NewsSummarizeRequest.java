package com.aicoach.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NewsSummarizeRequest(
        @NotBlank(message = "Content is required for summarization")
        @Size(max = 20000, message = "Content must be at most 20000 characters")
        String content) {

    public NewsSummarizeRequest {
        content = content == null ? null : content.trim();
    }
}
