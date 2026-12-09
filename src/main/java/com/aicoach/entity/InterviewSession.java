package com.aicoach.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "interview_sessions")
public class InterviewSession {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "context", columnDefinition = "TEXT")
    private String context;

    @Column(name = "talk_pct")
    private Double talkPct;

    @Column(name = "face_visible_pct")
    private Double faceVisiblePct;

    @Column(name = "eye_contact_pct")
    private Double eyeContactPct;

    @Column(name = "avg_wpm")
    private Double avgWpm;

    @Column(name = "words")
    private Integer words;

    @Column(name = "fillers")
    private Integer fillers;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected InterviewSession() {
    }

    public InterviewSession(String id, String userId) {
        this.id = id;
        this.userId = userId;
    }

    @PrePersist
    void onCreate() {
        if (this.id == null || this.id.isBlank()) {
            this.id = UUID.randomUUID().toString();
        }
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getContext() {
        return context;
    }

    public void setContext(String context) {
        this.context = context;
    }

    public Double getTalkPct() {
        return talkPct;
    }

    public void setTalkPct(Double talkPct) {
        this.talkPct = talkPct;
    }

    public Double getFaceVisiblePct() {
        return faceVisiblePct;
    }

    public void setFaceVisiblePct(Double faceVisiblePct) {
        this.faceVisiblePct = faceVisiblePct;
    }

    public Double getEyeContactPct() {
        return eyeContactPct;
    }

    public void setEyeContactPct(Double eyeContactPct) {
        this.eyeContactPct = eyeContactPct;
    }

    public Double getAvgWpm() {
        return avgWpm;
    }

    public void setAvgWpm(Double avgWpm) {
        this.avgWpm = avgWpm;
    }

    public Integer getWords() {
        return words;
    }

    public void setWords(Integer words) {
        this.words = words;
    }

    public Integer getFillers() {
        return fillers;
    }

    public void setFillers(Integer fillers) {
        this.fillers = fillers;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
