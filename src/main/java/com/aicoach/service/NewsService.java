package com.aicoach.service;

import com.aicoach.dto.NewsItem;
import com.aicoach.dto.NewsQuery;
import com.aicoach.dto.NewsResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class NewsService {

    private static final List<String> TECH_FILTER_KEYWORDS = List.of(
            "programming", "software", "development", "code", "api", "database",
            "ai", "machine learning", "tech", "startup", "app", "web",
            "javascript", "python", "java", "cloud", "devops");

    private final NewsSourceClient newsSourceClient;

    public NewsService(NewsSourceClient newsSourceClient) {
        this.newsSourceClient = newsSourceClient;
    }

    @Cacheable("techNews")
    public List<NewsItem> fetchTechNews() {
        CompletableFuture<List<NewsItem>> hnFuture =
                CompletableFuture.supplyAsync(newsSourceClient::fetchHackerNews)
                        .exceptionally(ex -> List.of());
        CompletableFuture<List<NewsItem>> redditFuture =
                CompletableFuture.supplyAsync(newsSourceClient::fetchRedditTech)
                        .exceptionally(ex -> List.of());

        CompletableFuture.allOf(hnFuture, redditFuture).join();

        List<NewsItem> combined = new ArrayList<>();
        combined.addAll(hnFuture.join());
        combined.addAll(redditFuture.join());

        return combined.stream()
                .filter(this::isTechRelevant)
                .sorted(Comparator.comparingLong(this::publishedEpochMillis).reversed())
                .limit(50)
                .toList();
    }

    public NewsResponse queryNews(NewsQuery query, List<NewsItem> allNews) {
        String sourceStatus = allNews.isEmpty() ? "unavailable" : "live";

        String category = query.category();
        String search = query.search() == null ? null : query.search().toLowerCase(Locale.ROOT);
        String source = query.source();

        List<NewsItem> filtered = new ArrayList<>(allNews.stream()
                .filter(item -> category == null || category.isBlank() || "all".equals(category)
                        || category.equals(item.category()))
                .filter(item -> source == null || source.isBlank() || "all".equals(source)
                        || source.equals(item.source()))
                .filter(item -> matchesSearch(item, search))
                .toList());

        if ("latest".equals(query.sortBy())) {
            filtered.sort(Comparator.comparingLong(this::publishedEpochMillis).reversed());
        } else if ("trending".equals(query.sortBy())) {
            filtered.sort(Comparator
                    .comparingInt((NewsItem item) -> item.score() != null ? item.score() : 0)
                    .reversed()
                    .thenComparing(Comparator.comparingLong(this::publishedEpochMillis).reversed()));
        }

        int total = filtered.size();
        int offset = query.resolvedOffset();
        int limit = query.resolvedLimit();
        int fromIndex = Math.min(offset, total);
        int toIndex = Math.min(fromIndex + limit, total);
        List<NewsItem> page = filtered.subList(fromIndex, toIndex);

        return new NewsResponse(sourceStatus, page, total, offset + limit < total);
    }

    private boolean isTechRelevant(NewsItem item) {
        if (!"tech".equals(item.category())) {
            return true;
        }
        String lowerTitle = item.title() == null ? "" : item.title().toLowerCase(Locale.ROOT);
        return TECH_FILTER_KEYWORDS.stream().anyMatch(lowerTitle::contains);
    }

    private boolean matchesSearch(NewsItem item, String searchLower) {
        if (searchLower == null || searchLower.isBlank()) {
            return true;
        }
        if (item.title() != null && item.title().toLowerCase(Locale.ROOT).contains(searchLower)) {
            return true;
        }
        if (item.summary() != null && item.summary().toLowerCase(Locale.ROOT).contains(searchLower)) {
            return true;
        }
        return item.tags() != null && item.tags().stream()
                .anyMatch(tag -> tag.toLowerCase(Locale.ROOT).contains(searchLower));
    }

    private long publishedEpochMillis(NewsItem item) {
        try {
            return Instant.parse(item.publishedAt()).toEpochMilli();
        } catch (Exception ex) {
            return 0L;
        }
    }
}
