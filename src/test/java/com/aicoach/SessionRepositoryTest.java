package com.aicoach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.aicoach.entity.InterviewSession;
import com.aicoach.entity.User;
import com.aicoach.repository.InterviewSessionRepository;
import com.aicoach.repository.InterviewSessionRepository.SessionSummaryRow;
import com.aicoach.repository.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class SessionRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InterviewSessionRepository sessionRepository;

    @Test
    void summaryQueryComputesCountsSumsAndIgnoresNullAverages() {
        User user = userRepository.save(new User("sql_candidate", "hashed"));
        Instant now = Instant.now();

        InterviewSession s1 = new InterviewSession("s1", user.getId());
        s1.setStartedAt(now.minus(2, ChronoUnit.HOURS));
        s1.setDurationSeconds(180);
        s1.setStatus("completed");
        s1.setEyeContactPct(80.0);
        s1.setAvgWpm(140.0);
        sessionRepository.save(s1);

        InterviewSession s2 = new InterviewSession("s2", user.getId());
        s2.setStartedAt(now.minus(1, ChronoUnit.HOURS));
        s2.setDurationSeconds(120);
        s2.setStatus("paused");
        // Camera was off and no speech recognized -> nulls must NOT be treated as 0
        s2.setEyeContactPct(null);
        s2.setAvgWpm(null);
        sessionRepository.save(s2);

        InterviewSession oldSession = new InterviewSession("s3", user.getId());
        oldSession.setStartedAt(now.minus(10, ChronoUnit.DAYS));
        oldSession.setDurationSeconds(600);
        oldSession.setStatus("completed");
        oldSession.setEyeContactPct(20.0);
        oldSession.setAvgWpm(100.0);
        sessionRepository.save(oldSession);

        SessionSummaryRow row = sessionRepository.summarizeByUserAndTimeframe(
                user.getId(), now.minus(7, ChronoUnit.DAYS), now);

        assertEquals(2L, row.getTotalCount());
        assertEquals(1L, row.getCompletedCount());
        assertEquals(300L, row.getTotalDurationSeconds());
        assertEquals(80.0, row.getAvgEyeContactPct());
        assertEquals(140.0, row.getAvgWpm());
    }

    @Test
    void summaryQueryReturnsNullAveragesWhenAllMetricsAreNull() {
        User user = userRepository.save(new User("null_metrics_user", "hashed"));
        Instant now = Instant.now();

        InterviewSession s = new InterviewSession("s_null", user.getId());
        s.setStartedAt(now.minus(1, ChronoUnit.HOURS));
        s.setDurationSeconds(60);
        s.setStatus("completed");
        sessionRepository.save(s);

        SessionSummaryRow row = sessionRepository.summarizeByUserAndTimeframe(
                user.getId(), now.minus(1, ChronoUnit.DAYS), now);

        assertEquals(1L, row.getTotalCount());
        assertNull(row.getAvgEyeContactPct());
        assertNull(row.getAvgWpm());
    }
}
