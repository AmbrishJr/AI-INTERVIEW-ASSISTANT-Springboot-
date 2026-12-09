package com.aicoach.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record UpsertSessionRequest(
        @Size(max = 64, message = "Session id must be at most 64 characters")
        String id,
        @NotNull(message = "startedAt is required")
        Instant startedAt,
        @Min(value = 0, message = "durationSeconds must be >= 0")
        int durationSeconds,
        @NotNull(message = "status is required")
        @Pattern(regexp = "active|paused|completed", message = "status must be active, paused, or completed")
        String status,
        @Size(max = 500, message = "context must be at most 500 characters")
        String context,
        @DecimalMin(value = "0.0", message = "talkPct must be >= 0")
        @DecimalMax(value = "100.0", message = "talkPct must be <= 100")
        Double talkPct,
        @DecimalMin(value = "0.0", message = "faceVisiblePct must be >= 0")
        @DecimalMax(value = "100.0", message = "faceVisiblePct must be <= 100")
        Double faceVisiblePct,
        @DecimalMin(value = "0.0", message = "eyeContactPct must be >= 0")
        @DecimalMax(value = "100.0", message = "eyeContactPct must be <= 100")
        Double eyeContactPct,
        @DecimalMin(value = "0.0", message = "avgWpm must be >= 0")
        Double avgWpm,
        @Min(value = 0, message = "words must be >= 0")
        Integer words,
        @Min(value = 0, message = "fillers must be >= 0")
        Integer fillers) {
}
