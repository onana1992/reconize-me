ALTER TABLE staff_sessions ADD COLUMN last_seen_at TIMESTAMP(6);

UPDATE staff_sessions SET last_seen_at = created_at WHERE last_seen_at IS NULL;

ALTER TABLE staff_sessions ALTER COLUMN last_seen_at SET NOT NULL;
