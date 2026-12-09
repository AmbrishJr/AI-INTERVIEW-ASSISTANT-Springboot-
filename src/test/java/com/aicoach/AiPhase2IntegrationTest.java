package com.aicoach;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aicoach.service.GroqChatClient;
import com.aicoach.service.UserService.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.ai.api-key=test-groq-key")
class AiPhase2IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroqChatClient groqChatClient;

    private AuthenticatedUser testUser() {
        return new AuthenticatedUser("user-1", "candidate", "hash");
    }

    @Test
    void chatReturnsResponseAndHandlesEmptyReply() throws Exception {
        when(groqChatClient.complete(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("Practice STAR stories aloud.");

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"How do I prepare?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("Practice STAR stories aloud."));

        when(groqChatClient.complete(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("");

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Empty?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response")
                        .value("I'm sorry, I couldn't process that request. Please try again."));
    }

    @Test
    void newsSummarizeParsesJsonAndFallsBackOnInvalidOutput() throws Exception {
        when(groqChatClient.complete(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("```json\n{\"summary\":\"Short summary\",\"keyPoints\":[\"Point 1\"],\"techStack\":[\"Java\"],\"impact\":\"High\"}\n```");

        mockMvc.perform(post("/api/news/summarize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Java 21 adds virtual threads.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Short summary"))
                .andExpect(jsonPath("$.techStack[0]").value("Java"));

        when(groqChatClient.complete(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("not json");

        mockMvc.perform(post("/api/news/summarize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Java 21 adds virtual threads.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("fallback"))
                .andExpect(jsonPath("$.summary").value("Unable to summarize this excerpt."));
    }

    @Test
    void analyticsInsightsAndExplainValidateOutputAndReturn502WhenInvalid() throws Exception {
        mockMvc.perform(post("/api/analytics/insights")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"general\",\"data\":{\"sessions\":3}}"))
                .andExpect(status().isUnauthorized());

        when(groqChatClient.complete(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("""
                        {
                          "insights": [
                            {
                              "type": "trend",
                              "title": "Steady pace",
                              "description": "Your WPM stayed consistent.",
                              "impact": "medium",
                              "actionable": true,
                              "recommendation": "Keep practicing."
                            }
                          ],
                          "summary": "Good progress"
                        }
                        """);

        mockMvc.perform(post("/api/analytics/insights")
                        .with(user(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"general\",\"data\":{\"sessions\":3}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.insights[0].title").value("Steady pace"))
                .andExpect(jsonPath("$.summary").value("Good progress"));

        when(groqChatClient.complete(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("{\"insights\":[{\"type\":\"invalid_type\"}]}");

        mockMvc.perform(post("/api/analytics/insights")
                        .with(user(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"general\",\"data\":{\"sessions\":3}}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message")
                        .value("The AI service returned an invalid response. Please try again."));

        when(groqChatClient.complete(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("{\"explanation\":\"\"}");

        mockMvc.perform(post("/api/analytics/explain")
                        .with(user(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chartType\":\"wpm\",\"data\":[120,130]}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message")
                        .value("The AI service returned an invalid explanation. Please try again."));
    }

    @Test
    void aiInsightsCachesBySha256AndFallsBackOnError() throws Exception {
        when(groqChatClient.complete(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("{\"summary\":\"Trend summary\",\"insights\":[]}");

        String payload = "{\"type\":\"trend\",\"data\":{\"metric\":42},\"timeframe\":\"7d\"}";

        mockMvc.perform(post("/api/ai/insights")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Trend summary"));

        mockMvc.perform(post("/api/ai/insights")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Trend summary"));

        verify(groqChatClient, times(1)).complete(anyString(), anyString(), anyInt(), anyDouble());

        when(groqChatClient.complete(anyString(), anyString(), anyInt(), anyDouble()))
                .thenThrow(new RuntimeException("Groq down"));

        mockMvc.perform(post("/api/ai/insights")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"anomaly\",\"data\":{\"metric\":99}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("fallback"))
                .andExpect(jsonPath("$.insights[0].title").value("Analysis Limited"));
    }
}
