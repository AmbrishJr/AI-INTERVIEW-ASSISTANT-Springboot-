package com.aicoach.exception;

public class AiNotConfiguredException extends RuntimeException {

    public AiNotConfiguredException() {
        super("AI coaching is not configured. Your practice measurements are still available.");
    }
}
