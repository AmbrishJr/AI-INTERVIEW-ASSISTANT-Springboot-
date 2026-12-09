package com.aicoach.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @NotBlank(message = "Message is required")
        @Size(max = 8000, message = "Message must be at most 8000 characters")
        String message) {

    public ChatRequest {
        message = message == null ? null : message.trim();
    }
}
