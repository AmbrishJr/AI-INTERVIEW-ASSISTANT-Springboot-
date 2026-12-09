package com.aicoach.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(String message, List<ErrorDetail> errors) {

    public ApiErrorResponse(String message) {
        this(message, null);
    }

    public record ErrorDetail(String message, List<String> path) {
    }
}
