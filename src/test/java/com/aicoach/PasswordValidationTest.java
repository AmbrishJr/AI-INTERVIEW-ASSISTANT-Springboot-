package com.aicoach;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.aicoach.dto.RegisterRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PasswordValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void accepts72AsciiBytes() {
        RegisterRequest req = new RegisterRequest("user1", "a".repeat(72));
        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(req);
        assertTrue(violations.isEmpty());
    }

    @Test
    void rejectsMultiBytePasswordExceeding72Utf8Bytes() {
        // 19 rocket emojis = 19 chars (<= 72 chars), but 19 * 4 = 76 UTF-8 bytes (> 72 bytes)
        String multiBytePassword = "\uD83D\uDE80".repeat(19);
        RegisterRequest req = new RegisterRequest("user1", multiBytePassword);
        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getMessage().contains("72 bytes")));
    }

    @Test
    void doesNotTrimPasswordSpaces() {
        // 6 spaces is valid because passwords are never trimmed
        RegisterRequest req = new RegisterRequest("user1", "      ");
        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(req);
        assertTrue(violations.isEmpty());
    }
}
