CREATE TABLE IF NOT EXISTS interview_sessions (
  id VARCHAR(64) PRIMARY KEY,
  user_id VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  started_at TIMESTAMP WITH TIME ZONE NOT NULL,
  duration_seconds INTEGER NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL CHECK (status IN ('active', 'paused', 'completed')),
  context TEXT,
  talk_pct DOUBLE PRECISION,
  face_visible_pct DOUBLE PRECISION,
  eye_contact_pct DOUBLE PRECISION,
  avg_wpm DOUBLE PRECISION,
  words INTEGER,
  fillers INTEGER,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_interview_sessions_user_started
  ON interview_sessions (user_id, started_at DESC);
