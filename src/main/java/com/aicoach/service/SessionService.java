package com.aicoach.service;

import com.aicoach.dto.SessionResponse;
import com.aicoach.dto.SessionSummaryResponse;
import com.aicoach.dto.UpsertSessionRequest;
import com.aicoach.entity.InterviewSession;
import com.aicoach.repository.InterviewSessionRepository;
import com.aicoach.repository.InterviewSessionRepository.SessionSummaryRow;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SessionService {

    private final InterviewSessionRepository repository;

    public SessionService(InterviewSessionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SessionResponse upsert(String userId, UpsertSessionRequest request) {
        InterviewSession session;
        String requestedId = request.id() != null && !request.id().isBlank() ? request.id().trim() : null;
        if (requestedId != null) {
            session = repository.findByIdAndUserId(requestedId, userId).orElseGet(() -> {
                if (repository.existsById(requestedId)) {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found");
                }
                return new InterviewSession(requestedId, userId);
            });
        } else {
            session = new InterviewSession(null, userId);
        }

        session.setStartedAt(request.startedAt());
        session.setDurationSeconds(request.durationSeconds());
        session.setStatus(request.status());
        session.setContext(request.context());
        session.setTalkPct(request.talkPct());
        session.setFaceVisiblePct(request.faceVisiblePct());
        session.setEyeContactPct(request.eyeContactPct());
        session.setAvgWpm(request.avgWpm());
        session.setWords(request.words());
        session.setFillers(request.fillers());

        return SessionResponse.from(repository.save(session));
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> list(String userId, int limit) {
        return repository.findByUserIdOrderByStartedAtDesc(userId, PageRequest.of(0, limit))
                .stream()
                .map(SessionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SessionSummaryResponse summarize(String userId, String timeframe) {
        Instant now = Instant.now();
        Instant from = now.minus(Duration.ofDays(daysFor(timeframe)));
        SessionSummaryRow row = repository.summarizeByUserAndTimeframe(userId, from, now);

        long totalMinutes = Math.round(row.getTotalDurationSeconds() / 60.0);
        Integer avgEyeContact = row.getAvgEyeContactPct() == null
                ? null : (int) Math.round(row.getAvgEyeContactPct());
        Integer avgWpm = row.getAvgWpm() == null
                ? null : (int) Math.round(row.getAvgWpm());

        return new SessionSummaryResponse(
                timeframe,
                row.getTotalCount(),
                row.getCompletedCount(),
                totalMinutes,
                avgEyeContact,
                avgWpm);
    }

    private long daysFor(String timeframe) {
        return switch (timeframe) {
            case "24h" -> 1;
            case "30d" -> 30;
            case "90d" -> 90;
            default -> 7;
        };
    }
}
