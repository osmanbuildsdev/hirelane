-- One-time codes that connect the browser extension without typing a password. Only a SHA-256
-- hash of the code is stored; a code works once and expires after a few minutes.

CREATE TABLE pairing_codes (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    code_hash  VARCHAR(64) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_pairing_codes_hash ON pairing_codes (code_hash);
CREATE INDEX idx_pairing_codes_user ON pairing_codes (user_id);
