CREATE TABLE staff_invites (
    id            CHAR(36)     NOT NULL,
    email         VARCHAR(255) NOT NULL,
    role          VARCHAR(32)  NOT NULL,
    token_hash    VARCHAR(64)  NOT NULL,
    expires_at    TIMESTAMP(6) NOT NULL,
    accepted_at   TIMESTAMP(6),
    pending_key   VARCHAR(255),
    created_at    TIMESTAMP(6) NOT NULL,
    invited_by    CHAR(36)     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_staff_invites_pending UNIQUE (pending_key),
    CONSTRAINT fk_staff_invites_actor FOREIGN KEY (invited_by) REFERENCES staff_users (id)
);

CREATE INDEX idx_staff_invites_token ON staff_invites (token_hash);
