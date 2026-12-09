package com.aicoach.service;

public interface GroqChatClient {

    String complete(String systemPrompt, String userPrompt, int maxTokens, double temperature);
}
