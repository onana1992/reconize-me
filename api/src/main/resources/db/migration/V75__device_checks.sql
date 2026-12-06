CREATE TABLE verification_device_checks (
    verification_id   CHAR(36)      NOT NULL,
    organization_id   CHAR(36)      NOT NULL,
    fingerprint_hash  CHAR(64)      NOT NULL,
    ip_hash           CHAR(64),
    account_hash      CHAR(64),
    ip_country        CHAR(2),
    reputation_score  DECIMAL(4, 3),
    effect            VARCHAR(16)   NOT NULL,
    reason_code       VARCHAR(64),
    created_at        TIMESTAMP(6)  NOT NULL,
    PRIMARY KEY (verification_id),
    CONSTRAINT fk_device_checks_verification FOREIGN KEY (verification_id) REFERENCES verifications (id)
);

CREATE INDEX idx_device_checks_fingerprint ON verification_device_checks (organization_id, fingerprint_hash, created_at);
CREATE INDEX idx_device_checks_ip ON verification_device_checks (organization_id, ip_hash, created_at);
CREATE INDEX idx_device_checks_account ON verification_device_checks (organization_id, account_hash, created_at);

ALTER TABLE idv_policies
    ADD COLUMN device_risk_outcome VARCHAR(16) NOT NULL DEFAULT 'REVIEW',
    ADD COLUMN velocity_window_seconds INT NOT NULL DEFAULT 86400,
    ADD COLUMN velocity_device_max INT NOT NULL DEFAULT 3,
    ADD COLUMN velocity_ip_max INT NOT NULL DEFAULT 5,
    ADD COLUMN velocity_account_max INT NOT NULL DEFAULT 3,
    ADD COLUMN ip_reputation_at DECIMAL(4, 3) NOT NULL DEFAULT 0.900;
