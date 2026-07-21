-- Run once when upgrading an existing intelligence_db installation.
USE intelligence_db;

ALTER TABLE intelligence_records
    ADD COLUMN document_type VARCHAR(16) NOT NULL DEFAULT 'DOCX' AFTER raw_text,
    ADD COLUMN mime_type VARCHAR(150) NULL AFTER document_type,
    ADD COLUMN file_hash CHAR(64) NULL AFTER mime_type,
    ADD COLUMN parser_version VARCHAR(50) NULL AFTER file_hash,
    ADD COLUMN parse_status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' AFTER parser_version,
    ADD COLUMN parse_error VARCHAR(1000) NULL AFTER parse_status,
    ADD COLUMN ocr_confidence DECIMAL(5,4) NULL AFTER parse_error,
    ADD UNIQUE INDEX uk_record_file_hash (file_hash),
    ADD INDEX idx_parse_status (parse_status);

ALTER TABLE intelligence_items
    ADD COLUMN source_locator VARCHAR(255) NULL AFTER evidence;

ALTER TABLE intelligence_attachments
    ADD COLUMN source_locator VARCHAR(255) NULL AFTER related_entity;
