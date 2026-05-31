-- KosmoSkan Database Schema
-- Migration V1: Initial schema

CREATE TABLE IF NOT EXISTS works (
    id          BIGSERIAL PRIMARY KEY,
    student_name VARCHAR(255) NOT NULL,
    file_name   VARCHAR(255) NOT NULL,
    file_path   VARCHAR(512) NOT NULL,
    file_size   BIGINT NOT NULL,
    mime_type   VARCHAR(100),
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status      VARCHAR(50) NOT NULL DEFAULT 'UPLOADED'
);

CREATE TABLE IF NOT EXISTS reports (
    id              BIGSERIAL PRIMARY KEY,
    work_id         BIGINT NOT NULL REFERENCES works(id) ON DELETE CASCADE,
    status          VARCHAR(50) NOT NULL,
    file_size_ok    BOOLEAN NOT NULL,
    format_ok       BOOLEAN NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    file_format     VARCHAR(50),
    remarks         TEXT,
    word_cloud_path VARCHAR(512),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_reports_work_id ON reports(work_id);
CREATE INDEX IF NOT EXISTS idx_works_student_name ON works(student_name);
CREATE INDEX IF NOT EXISTS idx_works_status ON works(status);
