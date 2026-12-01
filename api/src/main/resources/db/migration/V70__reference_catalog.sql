CREATE TABLE authenticity_entries (
    id                  CHAR(36)     NOT NULL,
    document_id         VARCHAR(96)  NOT NULL,
    version             VARCHAR(32)  NOT NULL,
    checksum_present    BOOLEAN      NOT NULL,
    created_at          TIMESTAMP(6) NOT NULL,
    updated_at          TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_authenticity_entries_document UNIQUE (document_id)
);

CREATE TABLE platform_floors (
    id                          VARCHAR(16)   NOT NULL,
    ocr_review_at               DOUBLE PRECISION NOT NULL,
    liveness_pass_at            DOUBLE PRECISION NOT NULL,
    face_match_fail_at          DOUBLE PRECISION NOT NULL,
    face_match_pass_at          DOUBLE PRECISION NOT NULL,
    link_ttl_seconds            INT           NOT NULL,
    max_capture_attempts        INT           NOT NULL,
    max_liveness_attempts       INT           NOT NULL,
    auth_approval               DECIMAL(4, 3) NOT NULL,
    auth_review                 DECIMAL(4, 3) NOT NULL,
    auth_liveness               DECIMAL(4, 3) NOT NULL,
    auth_liveness_disableable   BOOLEAN       NOT NULL,
    aml_review                  DECIMAL(4, 3) NOT NULL,
    aml_confirm                 DECIMAL(4, 3) NOT NULL,
    aml_confirm_floor           DECIMAL(4, 3) NOT NULL,
    aml_sanction_required       BOOLEAN       NOT NULL,
    updated_at                  TIMESTAMP(6)  NOT NULL,
    PRIMARY KEY (id)
);
