package com.aicoach;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aicoach.dto.NewsItem;
import com.aicoach.service.NewsSourceClient;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NewsPhase3IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NewsSourceClient newsSourceClient;

    @Test
    void newsEndpointCachesValidatesAndReturnsLiveNews() throws Exception {
        when(newsSourceClient.fetchHackerNews()).thenReturn(List.of(
                new NewsItem("hn_1", "AI Interview Prep", "https://example.com/ai",
                        "Summary", "2026-12-09T10:00:00Z", "Hacker News", "tech", List.of("ai"), null)));
        when(newsSourceClient.fetchRedditTech()).thenReturn(List.of());

        mockMvc.perform(get("/api/news").param("limit", "-3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation error"));

        mockMvc.perform(get("/api/news"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("live"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.hasMore").value(false))
                .andExpect(jsonPath("$.news[0].id").value("hn_1"));

        mockMvc.perform(get("/api/news"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));

        verify(newsSourceClient, times(1)).fetchHackerNews();
    }

    @Test
    void productPulseReturnsUnavailableShape() throws Exception {
        mockMvc.perform(get("/api/product/pulse"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kpis").doesNotExist())
                .andExpect(jsonPath("$.insights").isArray())
                .andExpect(jsonPath("$.source").value("unavailable"))
                .andExpect(jsonPath("$.lastUpdated").doesNotExist());
    }
}
