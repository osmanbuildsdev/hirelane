-- Autofill: the details a user fills application forms with, and their own answers to common
-- questions. Both stay on this server; contact details are never sent to the AI provider.

CREATE TABLE profiles (
    user_id    UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    data       JSONB       NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE answer_bank (
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    question   VARCHAR(500) NOT NULL,
    answer     TEXT         NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_answer_bank_user ON answer_bank (user_id, created_at);
