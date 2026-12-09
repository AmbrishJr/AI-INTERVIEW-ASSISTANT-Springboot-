package com.aicoach.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

@Component
public class PromptLoader {

    private final ResourceLoader resourceLoader;
    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public PromptLoader(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    public String load(String filename) {
        return cache.computeIfAbsent(filename, this::readPromptFile);
    }

    private String readPromptFile(String filename) {
        Resource resource = resourceLoader.getResource("classpath:prompts/" + filename);
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8).trim();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to load prompt file: " + filename, ex);
        }
    }
}
