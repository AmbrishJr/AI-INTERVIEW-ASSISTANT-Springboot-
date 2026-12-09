package com.aicoach.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidAnalyticsDataValidator implements ConstraintValidator<ValidAnalyticsData, JsonNode> {

    @Override
    public boolean isValid(JsonNode value, ConstraintValidatorContext context) {
        if (value == null || value.isNull()) {
            return false;
        }
        if (value.isObject()) {
            return true;
        }
        return value.isArray() && value.size() <= 100;
    }
}
