package com.aicoach.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Username is required")
        @Size(max = 80, message = "Username must be at most 80 characters")
        String username,
        @NotNull(message = "Password is required")
        @Size(min = 6, message = "Password must be at least 6 characters")
        @MaxUtf8Bytes(value = 72, message = "Password must be at most 72 bytes")
        String password) {

    public RegisterRequest {
        username = username == null ? null : username.trim();
        // Never trim password: spaces can be intentional characters in a user's password.
    }
}
