-- PatternPDF Phase 1 schema: uploaded/produced files and asynchronous jobs.

CREATE TABLE stored_file (
    id             UUID PRIMARY KEY,
    client_id      VARCHAR(64)  NOT NULL,
    original_name  VARCHAR(255) NOT NULL,
    storage_key    VARCHAR(255) NOT NULL UNIQUE,
    content_type   VARCHAR(100) NOT NULL,
    size_bytes     BIGINT       NOT NULL CHECK (size_bytes >= 0),
    page_count     INTEGER,
    sha256         CHAR(64)     NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL,
    expires_at     TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_stored_file_client ON stored_file (client_id);
CREATE INDEX idx_stored_file_expires ON stored_file (expires_at);

CREATE TABLE job (
    id               UUID PRIMARY KEY,
    client_id        VARCHAR(64)  NOT NULL,
    type             VARCHAR(64)  NOT NULL,
    status           VARCHAR(20)  NOT NULL,
    options          JSONB        NOT NULL DEFAULT '{}'::jsonb,
    input_file_ids   UUID[]       NOT NULL,
    output_file_ids  UUID[]       NOT NULL DEFAULT '{}',
    progress         INTEGER      NOT NULL DEFAULT 0 CHECK (progress BETWEEN 0 AND 100),
    error_message    TEXT,
    rerun_of         UUID REFERENCES job (id),
    created_at       TIMESTAMPTZ  NOT NULL,
    started_at       TIMESTAMPTZ,
    finished_at      TIMESTAMPTZ
);

CREATE INDEX idx_job_client_created ON job (client_id, created_at DESC);
