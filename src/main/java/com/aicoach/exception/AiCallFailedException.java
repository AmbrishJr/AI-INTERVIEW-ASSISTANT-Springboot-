package com.aicoach.exception;

public class AiCallFailedException extends RuntimeException {

    public AiCallFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
