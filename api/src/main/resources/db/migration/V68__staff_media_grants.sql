CREATE TABLE staff_media_grants (
    token            VARCHAR(64)  NOT NULL,
    staff_user_id    CHAR(36)     NOT NULL,
    organization_id  CHAR(36),
    object_key       VARCHAR(512) NOT NULL,
    content_type     VARCHAR(128) NOT NULL,
    resource_type    VARCHAR(32)  NOT NULL,
    resource_id      VARCHAR(64)  NOT NULL,
    kind             VARCHAR(32)  NOT NULL,
    expires_at       TIMESTAMP(6) NOT NULL,
    consumed_at      TIMESTAMP(6),
    created_at       TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (token),
    CONSTRAINT fk_staff_media_user FOREIGN KEY (staff_user_id) REFERENCES staff_users (id)
);
