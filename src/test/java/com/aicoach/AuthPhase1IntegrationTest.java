package com.aicoach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AuthPhase1IntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private PasswordEncoder passwordEncoder;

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
    void phase1AuthAndCrossCuttingContract() throws Exception {
        HttpResponse<String> meUnauth = get("/api/me", null);
        assertEquals(401, meUnauth.statusCode());
        assertEquals("Not authenticated", objectMapper.readTree(meUnauth.body()).get("message").asText());

        HttpResponse<String> blankUser = post("/api/register", "{\"username\":\"  \",\"password\":\"abcdef\"}", null);
        assertEquals(400, blankUser.statusCode());
        JsonNode blankJson = objectMapper.readTree(blankUser.body());
        assertEquals("Validation error", blankJson.get("message").asText());
        assertEquals("username", blankJson.get("errors").get(0).get("path").get(0).asText());

        HttpResponse<String> reg = post("/api/register", "{\"username\":\"candidate\",\"password\":\"practice123\"}", null);
        assertEquals(201, reg.statusCode());
        JsonNode regUser = objectMapper.readTree(reg.body()).get("user");
        assertTrue(regUser.hasNonNull("id"));
        assertEquals("candidate", regUser.get("username").asText());
        assertFalse(regUser.has("password"));

        HttpResponse<String> dup = post("/api/register", "{\"username\":\"candidate\",\"password\":\"practice123\"}", null);
        assertEquals(400, dup.statusCode());
        assertEquals("Username already exists", objectMapper.readTree(dup.body()).get("message").asText());

        HttpResponse<String> badLogin = post("/api/login", "{\"username\":\"candidate\",\"password\":\"wrongpass\"}", null);
        assertEquals(401, badLogin.statusCode());
        assertEquals("Invalid username or password", objectMapper.readTree(badLogin.body()).get("message").asText());

        HttpResponse<String> login = post("/api/login", "{\"username\":\" candidate \",\"password\":\"practice123\"}", null);
        assertEquals(200, login.statusCode());
        String setCookie = login.headers().firstValue("Set-Cookie").orElse(null);
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("HttpOnly"), "Expected HttpOnly in Set-Cookie: " + setCookie);
        assertTrue(setCookie.contains("SameSite=Lax"), "Expected SameSite=Lax in Set-Cookie: " + setCookie);
        String cookie = setCookie.split(";")[0];

        HttpResponse<String> meAuth = get("/api/me", cookie);
        assertEquals(200, meAuth.statusCode());
        assertEquals("candidate", objectMapper.readTree(meAuth.body()).get("user").get("username").asText());

        HttpResponse<String> protectedRes = get("/api/protected", cookie);
        assertEquals(200, protectedRes.statusCode());
        JsonNode protectedJson = objectMapper.readTree(protectedRes.body());
        assertEquals("This is a protected route", protectedJson.get("message").asText());
        assertEquals("candidate", protectedJson.get("user").get("username").asText());

        HttpResponse<String> notFound = get("/api/does-not-exist", null);
        assertEquals(404, notFound.statusCode());
        assertEquals("API route not found", objectMapper.readTree(notFound.body()).get("message").asText());

        HttpResponse<String> wrongMethod = get("/api/login", null);
        assertEquals(404, wrongMethod.statusCode());
        assertEquals("API route not found", objectMapper.readTree(wrongMethod.body()).get("message").asText());

        HttpResponse<String> malformed = post("/api/register", "{invalid-json", null);
        assertEquals(400, malformed.statusCode());
        assertEquals("Invalid request", objectMapper.readTree(malformed.body()).get("message").asText());

        String oversized = "{\"username\":\"" + "a".repeat(140_000) + "\",\"password\":\"practice123\"}";
        HttpResponse<String> tooLarge = post("/api/register", oversized, null);
        assertEquals(413, tooLarge.statusCode());
        assertEquals("Request is too large", objectMapper.readTree(tooLarge.body()).get("message").asText());

        // Chunked uploads have no Content-Length header, so the limit must be enforced while reading.
        HttpRequest chunked = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + "/api/register"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofInputStream(
                        () -> new java.io.ByteArrayInputStream(oversized.getBytes(java.nio.charset.StandardCharsets.UTF_8))))
                .build();
        HttpResponse<String> tooLargeChunked = httpClient.send(chunked, HttpResponse.BodyHandlers.ofString());
        assertEquals(413, tooLargeChunked.statusCode());
        assertEquals("Request is too large", objectMapper.readTree(tooLargeChunked.body()).get("message").asText());

        HttpResponse<String> logout = post("/api/logout", "{}", cookie);
        assertEquals(200, logout.statusCode());
        assertEquals("Logged out successfully", objectMapper.readTree(logout.body()).get("message").asText());

        HttpResponse<String> meAfterLogout = get("/api/me", cookie);
        assertEquals(401, meAfterLogout.statusCode());
    }

    @Test
    void verifiesNodeBcrypt2bHash() {
        String node2bHash = "$2b$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
        assertFalse(passwordEncoder.matches("wrong", node2bHash));
        String encoded = passwordEncoder.encode("practice123");
        String as2b = "$2b$" + encoded.substring(4);
        assertTrue(passwordEncoder.matches("practice123", as2b));
    }
}
