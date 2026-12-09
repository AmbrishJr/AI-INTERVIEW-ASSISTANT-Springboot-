package com.aicoach.controller;

import com.aicoach.dto.NewsSummarizeRequest;
import com.aicoach.service.NewsSummaryService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsSummaryService newsSummaryService;

    public NewsController(NewsSummaryService newsSummaryService) {
        this.newsSummaryService = newsSummaryService;
    }

    @PostMapping("/summarize")
    public JsonNode summarize(@Valid @RequestBody NewsSummarizeRequest request) {
        return newsSummaryService.summarize(request.content());
    }
}
