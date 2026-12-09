package com.aicoach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.aicoach.dto.NewsItem;
import com.aicoach.dto.NewsQuery;
import com.aicoach.dto.NewsResponse;
import com.aicoach.service.NewsService;
import com.aicoach.service.NewsSourceClient;
import java.util.List;
import org.junit.jupiter.api.Test;

class NewsServiceTest {

    private final NewsSourceClient stubClient = new NewsSourceClient() {
        @Override
        public List<NewsItem> fetchHackerNews() {
            return List.of(
                    new NewsItem("hn_1", "Java 21 Virtual Threads", "https://example.com/1",
                            "Summary one", "2026-12-09T10:00:00Z", "Hacker News", "tech", List.of("java"), null),
                    new NewsItem("hn_2", "Cooking Recipes", "https://example.com/2",
                            "Non tech", "2026-12-09T11:00:00Z", "Hacker News", "tech", List.of(), null)
            );
        }

        @Override
        public List<NewsItem> fetchRedditTech() {
            return List.of(
                    new NewsItem("reddit_1", "Hiring Java Backend Engineers", "https://reddit.com/r/jobs/1",
                            "Great role", "2026-12-09T09:00:00Z", "Reddit", "hiring", List.of("java"), 120),
                    new NewsItem("reddit_2", "Cloud DevOps Guide", "https://reddit.com/r/webdev/2",
                            "Kubernetes tips", "2026-12-09T12:00:00Z", "Reddit", "tech", List.of("cloud", "kubernetes"), 45)
            );
        }
    };

    private final NewsService newsService = new NewsService(stubClient);

    @Test
    void filtersNonTechAndCombinesBothSourcesInParallel() {
        List<NewsItem> items = newsService.fetchTechNews();
        assertEquals(3, items.size());
        assertEquals("reddit_2", items.get(0).id());
        assertEquals("hn_1", items.get(1).id());
        assertEquals("reddit_1", items.get(2).id());
    }

    @Test
    void supportsFilterSortAndPagination() {
        List<NewsItem> all = newsService.fetchTechNews();

        NewsResponse trending = newsService.queryNews(
                new NewsQuery("all", null, "all", "trending", 2, 0), all);
        assertEquals("live", trending.source());
        assertEquals(3, trending.total());
        assertTrue(trending.hasMore());
        assertEquals("reddit_1", trending.news().get(0).id());
        assertEquals("reddit_2", trending.news().get(1).id());

        NewsResponse search = newsService.queryNews(
                new NewsQuery(null, "kubernetes", null, "latest", 20, 0), all);
        assertEquals(1, search.total());
        assertFalse(search.hasMore());
        assertEquals("reddit_2", search.news().get(0).id());
    }

    @Test
    void oneSourceFailingDoesNotBreakTheOther() {
        NewsService partialService = new NewsService(new NewsSourceClient() {
            @Override
            public List<NewsItem> fetchHackerNews() {
                throw new RuntimeException("HN down");
            }

            @Override
            public List<NewsItem> fetchRedditTech() {
                return stubClient.fetchRedditTech();
            }
        });

        List<NewsItem> items = partialService.fetchTechNews();
        assertEquals(2, items.size());
    }
}
