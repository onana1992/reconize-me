CREATE TABLE staff_users (
    id              CHAR(36)     NOT NULL,
    email           VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(32)  NOT NULL,
    status          VARCHAR(16)  NOT NULL,
    created_at      TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_staff_users_email UNIQUE (email)
);

CREATE TABLE staff_sessions (
    token_hash      CHAR(64)     NOT NULL,
    staff_user_id   CHAR(36)     NOT NULL,
    created_at      TIMESTAMP(6) NOT NULL,
    expires_at      TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (token_hash),
    CONSTRAINT fk_staff_sessions_user FOREIGN KEY (staff_user_id) REFERENCES staff_users (id)
);

CREATE INDEX idx_staff_sessions_user ON staff_sessions (staff_user_id);
