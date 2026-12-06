ALTER TABLE verification_device_checks
    ADD COLUMN installation_hash VARCHAR(64);

CREATE INDEX idx_device_checks_installation
    ON verification_device_checks (organization_id, installation_hash, created_at);
