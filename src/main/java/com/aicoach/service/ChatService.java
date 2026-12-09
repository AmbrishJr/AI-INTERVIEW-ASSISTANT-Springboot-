package com.aicoach.service;

import com.aicoach.config.AiConfig.AiAvailability;
import com.aicoach.exception.AiCallFailedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final String EMPTY_FALLBACK = "I'm sorry, I couldn't process that request. Please try again.";

    private final AiAvailability aiAvailability;
    private final GroqChatClient groqChatClient;
    private final PromptLoader promptLoader;

    public ChatService(
            AiAvailability aiAvailability,
            GroqChatClient groqChatClient,
            PromptLoader promptLoader) {
        this.aiAvailability = aiAvailability;
        this.groqChatClient = groqChatClient;
        this.promptLoader = promptLoader;
    }

    public String chat(String message) {
        aiAvailability.requireConfigured();
        try {
            String reply = groqChatClient.complete(
                    promptLoader.load("chat-coach.txt"),
                    message,
                    300,
                    0.7);
            return (reply == null || reply.isBlank()) ? EMPTY_FALLBACK : reply;
        } catch (RuntimeException ex) {
            log.error("AI chat call failed", ex);
            throw new AiCallFailedException("Failed to get AI response. Please try again later.", ex);
        }
    }
}
