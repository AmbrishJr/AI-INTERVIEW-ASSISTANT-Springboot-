package com.aicoach;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aicoach.entity.User;
import com.aicoach.repository.UserRepository;
import com.aicoach.service.UserService.AuthenticatedUser;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SessionPhase4IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void sessionsRequireAuthAndIsolatePerUserAndSupportUpsert() throws Exception {
        mockMvc.perform(get("/api/sessions")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/sessions/summary")).andExpect(status().isUnauthorized());

        User userA = userRepository.save(new User("alice_sessions", "hash"));
        User userB = userRepository.save(new User("bob_sessions", "hash"));
        AuthenticatedUser authA = new AuthenticatedUser(userA.getId(), userA.getUsername(), "hash");
        AuthenticatedUser authB = new AuthenticatedUser(userB.getId(), userB.getUsername(), "hash");

        String startedAt = Instant.now().minusSeconds(120).toString();
        String createPayload = """
                {
                  "id": "sess-1",
                  "startedAt": "%s",
                  "durationSeconds": 120,
                  "status": "paused",
                  "context": "Java Backend",
                  "eyeContactPct": 75.0,
                  "avgWpm": 135.0
                }
                """.formatted(startedAt);

        mockMvc.perform(post("/api/sessions")
                        .with(user(authA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("sess-1"))
                .andExpect(jsonPath("$.status").value("paused"));

        // Upsert same id for userA
        String updatePayload = """
                {
                  "id": "sess-1",
                  "startedAt": "%s",
                  "durationSeconds": 240,
                  "status": "completed",
                  "context": "Java Backend",
                  "eyeContactPct": 82.0,
                  "avgWpm": 142.0
                }
                """.formatted(startedAt);

        mockMvc.perform(post("/api/sessions")
                        .with(user(authA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.durationSeconds").value(240));

        // User B cannot see User A's sessions
        mockMvc.perform(get("/api/sessions").with(user(authB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessions").isEmpty());

        // User B cannot overwrite User A's session id
        mockMvc.perform(post("/api/sessions")
                        .with(user(authB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isNotFound());

        // User A sees 1 session and accurate summary
        mockMvc.perform(get("/api/sessions?limit=10").with(user(authA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessions.length()").value(1))
                .andExpect(jsonPath("$.sessions[0].durationSeconds").value(240));

        mockMvc.perform(get("/api/sessions/summary?timeframe=7d").with(user(authA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.completedCount").value(1))
                .andExpect(jsonPath("$.totalMinutes").value(4))
                .andExpect(jsonPath("$.avgEyeContactPct").value(82))
                .andExpect(jsonPath("$.avgWpm").value(142));
    }
}
