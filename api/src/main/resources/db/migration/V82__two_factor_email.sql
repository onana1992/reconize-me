ALTER TABLE users ADD COLUMN two_factor_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN two_factor_enabled_at TIMESTAMP(6) NULL;

CREATE TABLE two_factor_challenges (
    id              CHAR(36)     NOT NULL,
    user_id         CHAR(36)     NOT NULL,
    purpose         VARCHAR(16)  NOT NULL,
    token_hash      CHAR(64)     NOT NULL,
    code_hash       CHAR(64)     NOT NULL,
    expires_at      TIMESTAMP(6) NOT NULL,
    consumed_at     TIMESTAMP(6) NULL,
    attempt_count   INT          NOT NULL DEFAULT 0,
    last_sent_at    TIMESTAMP(6) NOT NULL,
    created_at      TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_two_factor_token UNIQUE (token_hash),
    CONSTRAINT fk_two_factor_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_two_factor_user_purpose ON two_factor_challenges (user_id, purpose, consumed_at);
