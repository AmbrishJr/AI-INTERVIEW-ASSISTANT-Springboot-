package com.aicoach.controller;

import com.aicoach.dto.SessionResponse;
import com.aicoach.dto.SessionSummaryResponse;
import com.aicoach.dto.SessionsListResponse;
import com.aicoach.dto.UpsertSessionRequest;
import com.aicoach.service.SessionService;
import com.aicoach.service.UserService.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping
    public SessionResponse upsert(
            @Valid @RequestBody UpsertSessionRequest request,
            Authentication authentication) {
        AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();
        return sessionService.upsert(user.getId(), request);
    }

    @GetMapping
    public SessionsListResponse list(
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "limit must be at least 1")
            @Max(value = 100, message = "limit must be at most 100")
            int limit,
            Authentication authentication) {
        AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();
        return new SessionsListResponse(sessionService.list(user.getId(), limit));
    }

    @GetMapping("/summary")
    public SessionSummaryResponse summary(
            @RequestParam(defaultValue = "7d")
            @Pattern(regexp = "24h|7d|30d|90d", message = "timeframe must be 24h, 7d, 30d, or 90d")
            String timeframe,
            Authentication authentication) {
        AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();
        return sessionService.summarize(user.getId(), timeframe);
    }
}
