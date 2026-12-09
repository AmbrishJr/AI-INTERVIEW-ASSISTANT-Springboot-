package com.aicoach.controller;

import com.aicoach.dto.NewsQuery;
import com.aicoach.dto.NewsResponse;
import com.aicoach.dto.NewsSummarizeRequest;
import com.aicoach.service.NewsService;
import com.aicoach.service.NewsSummaryService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsService newsService;
    private final NewsSummaryService newsSummaryService;

    public NewsController(NewsService newsService, NewsSummaryService newsSummaryService) {
        this.newsService = newsService;
        this.newsSummaryService = newsSummaryService;
    }

    @GetMapping
    public NewsResponse getNews(@Valid NewsQuery query) {
        return newsService.queryNews(query, newsService.fetchTechNews());
    }

    @PostMapping("/summarize")
    public JsonNode summarize(@Valid @RequestBody NewsSummarizeRequest request) {
        return newsSummaryService.summarize(request.content());
    }
}
