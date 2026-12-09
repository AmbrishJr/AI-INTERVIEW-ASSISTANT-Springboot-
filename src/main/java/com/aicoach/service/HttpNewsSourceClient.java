package com.aicoach.service;

import com.aicoach.dto.NewsItem;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class HttpNewsSourceClient implements NewsSourceClient {

    private static final Logger log = LoggerFactory.getLogger(HttpNewsSourceClient.class);
    private static final String HN_TOP_URL = "https://hacker-news.firebaseio.com/v0/topstories.json";
    private static final String HN_ITEM_URL = "https://hacker-news.firebaseio.com/v0/item/{id}.json";
    private static final String REDDIT_URL =
            "https://www.reddit.com/r/programming+webdev+computerscience+cs_careers+jobs.json";
    private static final String REDDIT_USER_AGENT = "Mozilla/5.0 (compatible; NewsBot/1.0)";

    private static final List<String> TECH_TAG_KEYWORDS = List.of(
            "ai", "ml", "machine learning", "artificial intelligence",
            "react", "vue", "angular", "javascript", "typescript",
            "python", "java", "go", "rust", "c++", "c#",
            "aws", "azure", "gcp", "cloud", "kubernetes", "docker",
            "blockchain", "web3", "crypto", "nft", "startup",
            "saas", "api", "database", "microservices");

    private static final List<String> COMPANIES = List.of(
            "google", "microsoft", "apple", "amazon",
            "meta", "facebook", "tesla", "netflix");

    private final RestClient restClient;

    public HttpNewsSourceClient() {
        Duration timeout = Duration.ofSeconds(10);
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(timeout);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public List<NewsItem> fetchHackerNews() {
        try {
            long[] ids = restClient.get().uri(HN_TOP_URL).retrieve().body(long[].class);
            if (ids == null || ids.length == 0) {
                return List.of();
            }
            int limit = Math.min(20, ids.length);
            List<CompletableFuture<NewsItem>> futures = new ArrayList<>(limit);
            for (int i = 0; i < limit; i++) {
                long id = ids[i];
                futures.add(CompletableFuture.supplyAsync(() -> fetchHnItem(id)));
            }
            return futures.stream()
                    .map(CompletableFuture::join)
                    .filter(Objects::nonNull)
                    .toList();
        } catch (Exception ex) {
            log.error("Error fetching Hacker News", ex);
            return List.of();
        }
    }

    private NewsItem fetchHnItem(long id) {
        try {
            JsonNode story = restClient.get().uri(HN_ITEM_URL, id).retrieve().body(JsonNode.class);
            if (story == null || !story.hasNonNull("title") || !story.hasNonNull("url")) {
                return null;
            }
            String title = story.get("title").asText();
            String url = story.get("url").asText();
            String text = story.hasNonNull("text") ? story.get("text").asText() : "";
            String summary = text.isEmpty() ? "" : truncate(text.replaceAll("<[^>]*>", ""), 300) + "...";
            long epochSeconds = story.path("time").asLong(Instant.now().getEpochSecond());
            return new NewsItem(
                    "hn_" + id,
                    title,
                    url,
                    summary,
                    Instant.ofEpochSecond(epochSeconds).toString(),
                    "Hacker News",
                    categorizeHnStory(title),
                    extractTagsFromTitle(title),
                    null);
        } catch (Exception ex) {
            log.debug("Error fetching HN story {}", id, ex);
            return null;
        }
    }

    @Override
    public List<NewsItem> fetchRedditTech() {
        try {
            JsonNode root = restClient.get()
                    .uri(REDDIT_URL)
                    .header(HttpHeaders.USER_AGENT, REDDIT_USER_AGENT)
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null) {
                return List.of();
            }
            JsonNode children = root.path("data").path("children");
            if (!children.isArray()) {
                return List.of();
            }
            List<NewsItem> posts = new ArrayList<>();
            for (JsonNode child : children) {
                JsonNode data = child.path("data");
                String id = data.path("id").asText("");
                String title = data.path("title").asText("");
                String permalink = data.path("permalink").asText("");
                if (id.isEmpty() || title.isEmpty()) {
                    continue;
                }
                String selftext = data.path("selftext").asText("");
                String summary = selftext.isEmpty() ? "" : truncate(selftext, 300) + "...";
                long createdUtc = data.path("created_utc").asLong(Instant.now().getEpochSecond());
                String subreddit = data.path("subreddit").asText("");
                Integer score = data.has("score") && data.get("score").isNumber()
                        ? data.get("score").asInt()
                        : null;
                posts.add(new NewsItem(
                        "reddit_" + id,
                        title,
                        "https://reddit.com" + permalink,
                        summary,
                        Instant.ofEpochSecond(createdUtc).toString(),
                        "Reddit",
                        categorizeRedditPost(subreddit),
                        extractTagsFromTitle(title),
                        score));
            }
            return posts;
        } catch (Exception ex) {
            log.error("Error fetching Reddit", ex);
            return List.of();
        }
    }

    static String categorizeHnStory(String title) {
        String lower = title.toLowerCase(Locale.ROOT);
        if (lower.contains("hiring") || lower.contains("job") || lower.contains("career")) {
            return "hiring";
        }
        if (lower.contains("layoff") || lower.contains("fired") || lower.contains("cuts")) {
            return "layoffs";
        }
        if (lower.contains("internship") || lower.contains("intern")) {
            return "internships";
        }
        if (lower.contains("launch") || lower.contains("release") || lower.contains("project")) {
            return "projects";
        }
        return "tech";
    }

    static String categorizeRedditPost(String subreddit) {
        if ("cs_careers".equals(subreddit) || "jobs".equals(subreddit)) {
            return "hiring";
        }
        if ("computerscience".equals(subreddit)) {
            return "projects";
        }
        return "tech";
    }

    static List<String> extractTagsFromTitle(String title) {
        String lower = title.toLowerCase(Locale.ROOT);
        List<String> tags = new ArrayList<>();
        for (String keyword : TECH_TAG_KEYWORDS) {
            if (lower.contains(keyword)) {
                tags.add(keyword);
            }
        }
        for (String company : COMPANIES) {
            if (lower.contains(company)) {
                tags.add(Character.toUpperCase(company.charAt(0)) + company.substring(1));
            }
        }
        return tags.size() > 5 ? List.copyOf(tags.subList(0, 5)) : List.copyOf(tags);
    }

    private static String truncate(String text, int maxLen) {
        return text.length() <= maxLen ? text : text.substring(0, maxLen);
    }
}
