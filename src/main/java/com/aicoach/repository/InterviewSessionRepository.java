package com.aicoach.repository;

import com.aicoach.entity.InterviewSession;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InterviewSessionRepository extends JpaRepository<InterviewSession, String> {

    Optional<InterviewSession> findByIdAndUserId(String id, String userId);

    List<InterviewSession> findByUserIdOrderByStartedAtDesc(String userId, Pageable pageable);

    @Query("""
            SELECT
              COUNT(s) AS totalCount,
              COALESCE(SUM(CASE WHEN s.status = 'completed' THEN 1L ELSE 0L END), 0L) AS completedCount,
              COALESCE(SUM(s.durationSeconds), 0L) AS totalDurationSeconds,
              AVG(s.eyeContactPct) AS avgEyeContactPct,
              AVG(s.avgWpm) AS avgWpm
            FROM InterviewSession s
            WHERE s.userId = :userId
              AND s.startedAt >= :from
              AND s.startedAt <= :to
            """)
    SessionSummaryRow summarizeByUserAndTimeframe(
            @Param("userId") String userId,
            @Param("from") Instant from,
            @Param("to") Instant to);

    interface SessionSummaryRow {
        long getTotalCount();

        long getCompletedCount();

        long getTotalDurationSeconds();

        Double getAvgEyeContactPct();

        Double getAvgWpm();
    }
}
