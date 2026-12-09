package com.aicoach.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Username is required")
        @Size(max = 80, message = "Username must be at most 80 characters")
        String username,
        @NotNull(message = "Password is required")
        @Size(min = 1, max = 72, message = "Password is required")
        String password) {

    public LoginRequest {
        username = username == null ? null : username.trim();
    }
}
