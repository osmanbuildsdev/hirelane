-- Résumé file metadata, a cache key for AI match results, and ShedLock for scheduled jobs.

ALTER TABLE resumes
    ADD COLUMN original_filename VARCHAR(255),
    ADD COLUMN size_bytes        BIGINT;

-- Partial unique index: at most one default résumé per user.
CREATE UNIQUE INDEX uq_resumes_default_per_user ON resumes (user_id) WHERE is_default;

-- SHA-256 of the exact résumé text + posting text + model used; same inputs reuse the result.
ALTER TABLE match_results ADD COLUMN input_hash VARCHAR(64);
CREATE INDEX idx_match_cache ON match_results (application_id, resume_id, input_hash);

CREATE UNIQUE INDEX uq_reminders_pending_per_application
    ON reminders (application_id) WHERE status = 'PENDING';

CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMPTZ  NOT NULL,
    locked_at  TIMESTAMPTZ  NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
