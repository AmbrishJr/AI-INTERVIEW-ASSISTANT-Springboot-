package com.aicoach.controller;

import com.aicoach.dto.AiInsightsRequest;
import com.aicoach.service.AiInsightsService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiInsightsController {

    private final AiInsightsService aiInsightsService;

    public AiInsightsController(AiInsightsService aiInsightsService) {
        this.aiInsightsService = aiInsightsService;
    }

    @PostMapping("/insights")
    public JsonNode insights(@Valid @RequestBody AiInsightsRequest request) {
        return aiInsightsService.generateInsights(request);
    }
}
