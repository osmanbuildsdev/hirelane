-- Hirelane initial schema. Every user-owned row carries user_id so queries can be scoped (IDOR protection).

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    email         VARCHAR(320) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(200),
    locale        VARCHAR(5)   NOT NULL DEFAULT 'en',
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE user_settings (
    user_id             UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    follow_up_days      INT         NOT NULL DEFAULT 7,
    email_notifications BOOLEAN     NOT NULL DEFAULT FALSE,
    ai_provider         VARCHAR(20) NOT NULL DEFAULT 'OLLAMA'
);

CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked    BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

CREATE TABLE companies (
    id       UUID PRIMARY KEY,
    user_id  UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name     VARCHAR(200) NOT NULL,
    website  VARCHAR(500),
    logo_url VARCHAR(500),
    UNIQUE (user_id, name)
);

CREATE TABLE resumes (
    id             UUID PRIMARY KEY,
    user_id        UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    label          VARCHAR(120) NOT NULL,
    file_path      VARCHAR(500) NOT NULL,
    extracted_text TEXT,
    is_default     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_resumes_user ON resumes (user_id);

CREATE TABLE job_applications (
    id               UUID PRIMARY KEY,
    user_id          UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    company_id       UUID         NOT NULL REFERENCES companies (id),
    title            VARCHAR(200) NOT NULL,
    job_url          VARCHAR(1000),
    source           VARCHAR(30),
    status           VARCHAR(20)  NOT NULL,
    board_position   INT          NOT NULL,
    work_mode        VARCHAR(10),
    location         VARCHAR(200),
    salary_min       INT,
    salary_max       INT,
    currency         VARCHAR(3),
    description      TEXT,
    resume_id        UUID REFERENCES resumes (id) ON DELETE SET NULL,
    applied_at       TIMESTAMPTZ,
    last_activity_at TIMESTAMPTZ,
    notes            TEXT,
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT chk_status CHECK (status IN ('SAVED', 'APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED', 'WITHDRAWN')),
    CONSTRAINT chk_work_mode CHECK (work_mode IS NULL OR work_mode IN ('REMOTE', 'HYBRID', 'ONSITE')),
    CONSTRAINT chk_salary CHECK (salary_min IS NULL OR salary_max IS NULL OR salary_min <= salary_max)
);
CREATE INDEX idx_applications_board ON job_applications (user_id, status, board_position);

CREATE TABLE application_events (
    id             UUID PRIMARY KEY,
    application_id UUID        NOT NULL REFERENCES job_applications (id) ON DELETE CASCADE,
    type           VARCHAR(30) NOT NULL,
    from_status    VARCHAR(20),
    to_status      VARCHAR(20),
    payload        JSONB,
    created_at     TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_events_application ON application_events (application_id, created_at);

CREATE TABLE match_results (
    id               UUID PRIMARY KEY,
    application_id   UUID        NOT NULL REFERENCES job_applications (id) ON DELETE CASCADE,
    resume_id        UUID        NOT NULL REFERENCES resumes (id) ON DELETE CASCADE,
    score            INT         NOT NULL CHECK (score BETWEEN 0 AND 100),
    matched_keywords JSONB,
    missing_keywords JSONB,
    suggestions      JSONB,
    model            VARCHAR(100),
    created_at       TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_match_application ON match_results (application_id, created_at);

CREATE TABLE reminders (
    id             UUID PRIMARY KEY,
    user_id        UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    application_id UUID         NOT NULL REFERENCES job_applications (id) ON DELETE CASCADE,
    due_at         TIMESTAMPTZ  NOT NULL,
    message        VARCHAR(500),
    status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at     TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_reminders_due ON reminders (status, due_at);
