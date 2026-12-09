package com.aicoach.dto;

import com.aicoach.entity.InterviewSession;
import java.time.Instant;

public record SessionResponse(
        String id,
        Instant startedAt,
        int durationSeconds,
        String status,
        String context,
        Double talkPct,
        Double faceVisiblePct,
        Double eyeContactPct,
        Double avgWpm,
        Integer words,
        Integer fillers,
        Instant createdAt) {

    public static SessionResponse from(InterviewSession s) {
        return new SessionResponse(
                s.getId(),
                s.getStartedAt(),
                s.getDurationSeconds(),
                s.getStatus(),
                s.getContext(),
                s.getTalkPct(),
                s.getFaceVisiblePct(),
                s.getEyeContactPct(),
                s.getAvgWpm(),
                s.getWords(),
                s.getFillers(),
                s.getCreatedAt());
    }
}
