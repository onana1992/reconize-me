ALTER TABLE verification_device_checks
    ALTER COLUMN fingerprint_hash TYPE VARCHAR(64) USING rtrim(fingerprint_hash),
    ALTER COLUMN ip_hash TYPE VARCHAR(64) USING rtrim(ip_hash),
    ALTER COLUMN account_hash TYPE VARCHAR(64) USING rtrim(account_hash),
    ALTER COLUMN ip_country TYPE VARCHAR(2) USING rtrim(ip_country);
