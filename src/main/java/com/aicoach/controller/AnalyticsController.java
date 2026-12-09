package com.aicoach.controller;

import com.aicoach.dto.AnalyticsExplainRequest;
import com.aicoach.dto.AnalyticsInsightsRequest;
import com.aicoach.service.AnalyticsService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @PostMapping("/insights")
    public JsonNode insights(@Valid @RequestBody AnalyticsInsightsRequest request) {
        return analyticsService.generateInsights(request.data(), request.type(), request.timeframe());
    }

    @PostMapping("/explain")
    public JsonNode explain(@Valid @RequestBody AnalyticsExplainRequest request) {
        return analyticsService.explainChart(request.chartType(), request.data(), request.question());
    }
}
