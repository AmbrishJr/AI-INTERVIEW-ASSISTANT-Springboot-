package com.aicoach.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

public record NewsQuery(
        String category,
        String search,
        String source,
        @Pattern(regexp = "latest|trending|relevance", message = "Invalid sortBy")
        String sortBy,
        @Min(value = 1, message = "Limit must be at least 1")
        @Max(value = 100, message = "Limit must be at most 100")
        Integer limit,
        @Min(value = 0, message = "Offset must be at least 0")
        @Max(value = 10000, message = "Offset must be at most 10000")
        Integer offset) {

    public int resolvedLimit() {
        return limit != null ? limit : 20;
    }

    public int resolvedOffset() {
        return offset != null ? offset : 0;
    }
}
