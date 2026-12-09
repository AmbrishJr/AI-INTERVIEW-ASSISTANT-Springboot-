package com.aicoach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * Direct port of tests/unit/auth.test.ts from the Express backend, preserving the exact
 * sequence and assertions.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = "app.ai.api-key=")
class AuthRegressionIntegrationTest {

    @LocalServerPort
    private int port;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + path))
                .GET();
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String jsonBody, String cookie) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody));
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void authenticationLifecycleApiValidationAndSafeResponses() throws Exception {
        assertEquals(401, get("/api/me", null).statusCode());

        assertEquals(400, post("/api/register", "{\"username\":\"  \",\"password\":\"abcdef\"}", null).statusCode());

        HttpResponse<String> registration = post(
                "/api/register",
                "{\"username\":\"candidate_reg\",\"password\":\"practice123\"}",
                null);
        assertEquals(201, registration.statusCode());
        JsonNode createdUser = objectMapper.readTree(registration.body()).get("user");
        List<String> keys = new ArrayList<>();
        createdUser.fieldNames().forEachRemaining(keys::add);
        Collections.sort(keys);
        assertEquals(List.of("id", "username"), keys);

        assertEquals(400, post(
                "/api/register",
                "{\"username\":\"candidate_reg\",\"password\":\"practice123\"}",
                null).statusCode());

        assertEquals(401, post(
                "/api/login",
                "{\"username\":\"candidate_reg\",\"password\":\"wrongpass\"}",
                null).statusCode());

        HttpResponse<String> login = post(
                "/api/login",
                "{\"username\":\" candidate_reg \",\"password\":\"practice123\"}",
                null);
        assertEquals(200, login.statusCode());
        String setCookie = login.headers().firstValue("Set-Cookie").orElse(null);
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("SameSite=Lax"));
        String cookie = setCookie.split(";")[0];

        assertEquals(200, get("/api/me", cookie).statusCode());

        HttpResponse<String> protectedRes = get("/api/protected", cookie);
        assertEquals(200, protectedRes.statusCode());
        JsonNode protectedUser = objectMapper.readTree(protectedRes.body()).get("user");
        List<String> protectedKeys = new ArrayList<>();
        protectedUser.fieldNames().forEachRemaining(protectedKeys::add);
        Collections.sort(protectedKeys);
        assertEquals(List.of("id", "username"), protectedKeys);

        assertEquals(400, get("/api/news?limit=-3", null).statusCode());

        assertEquals(401, post("/api/analytics/insights", "{\"type\":\"general\",\"data\":{}}", null).statusCode());

        assertEquals(503, post("/api/chat", "{\"message\":\"Hello\"}", null).statusCode());

        assertEquals(503, post("/api/analytics/insights", "{\"type\":\"general\",\"data\":{}}", cookie).statusCode());

        assertEquals(200, post("/api/logout", "{}", cookie).statusCode());
        assertEquals(401, get("/api/me", cookie).statusCode());
    }
}
