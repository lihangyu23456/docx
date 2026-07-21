-- Intelligence System Database Schema
-- Create database if not exists
CREATE DATABASE IF NOT EXISTS intelligence_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE intelligence_db;

-- Intelligence Records Table
CREATE TABLE IF NOT EXISTS intelligence_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_file VARCHAR(255) NOT NULL COMMENT 'Source file name',
    document_path VARCHAR(500) COMMENT 'Document storage path',
    persons VARCHAR(2000) DEFAULT NULL COMMENT 'Person list as JSON array',
    time_value VARCHAR(100) COMMENT 'Time value',
    location VARCHAR(255) COMMENT 'Location',
    event TEXT COMMENT 'Event description',
    event_detail TEXT COMMENT 'Detailed event description',
    summary VARCHAR(1000) COMMENT 'Document intelligence summary',
    raw_text TEXT COMMENT 'Raw text content',
    document_type VARCHAR(16) NOT NULL DEFAULT 'DOCX' COMMENT 'DOCX, TXT or PDF',
    mime_type VARCHAR(150) DEFAULT NULL,
    file_hash CHAR(64) DEFAULT NULL COMMENT 'SHA-256 digest used for duplicate detection',
    parser_version VARCHAR(50) DEFAULT NULL,
    parse_status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    parse_error VARCHAR(1000) DEFAULT NULL,
    ocr_confidence DECIMAL(5,4) DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_source_file (source_file),
    UNIQUE INDEX uk_record_file_hash (file_hash),
    INDEX idx_parse_status (parse_status),
    INDEX idx_location (location(100)),
    INDEX idx_time_value (time_value),
    FULLTEXT INDEX ft_event_raw (event, raw_text)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Intelligence Attachments Table
CREATE TABLE IF NOT EXISTS intelligence_attachments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_id BIGINT NOT NULL COMMENT 'Associated record ID',
    item_id BIGINT NULL COMMENT 'Associated intelligence item ID',
    type ENUM('image', 'table') NOT NULL COMMENT 'Attachment type',
    file_name VARCHAR(255) NOT NULL COMMENT 'File name',
    file_path VARCHAR(500) NOT NULL COMMENT 'File storage path',
    related_entity VARCHAR(100) COMMENT 'Related entity (person/location/time)',
    source_locator VARCHAR(255) DEFAULT NULL COMMENT 'Page, paragraph or table locator',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_record_id (record_id),
    INDEX idx_item_id (item_id),
    INDEX idx_related_entity (related_entity),
    FOREIGN KEY (record_id) REFERENCES intelligence_records(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Structured intelligence items. One document can produce multiple searchable items.
CREATE TABLE IF NOT EXISTS intelligence_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_id BIGINT NOT NULL,
    item_order INT NOT NULL DEFAULT 1,
    persons VARCHAR(2000) DEFAULT NULL COMMENT 'Person list as JSON array',
    time_value VARCHAR(255) DEFAULT NULL,
    location VARCHAR(500) DEFAULT NULL,
    event VARCHAR(1000) NOT NULL,
    event_detail TEXT,
    summary VARCHAR(1000),
    evidence TEXT,
    source_locator VARCHAR(255) DEFAULT NULL COMMENT 'Page or paragraph containing the evidence',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_item_record (record_id),
    INDEX idx_item_time (time_value),
    INDEX idx_item_location (location(150)),
    FULLTEXT INDEX ft_item_content (event, event_detail, summary, evidence),
    CONSTRAINT fk_item_record FOREIGN KEY (record_id) REFERENCES intelligence_records(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS intelligence_item_entities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    type ENUM('person', 'location', 'time', 'country', 'organization') NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_item_entity (item_id, name, type),
    INDEX idx_item_entity_name (name),
    INDEX idx_item_entity_type_name (type, name),
    CONSTRAINT fk_item_entity_item FOREIGN KEY (item_id) REFERENCES intelligence_items(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE intelligence_attachments
    ADD CONSTRAINT fk_attachment_item FOREIGN KEY (item_id) REFERENCES intelligence_items(id) ON DELETE SET NULL;

-- Intelligence Relations Table
CREATE TABLE IF NOT EXISTS intelligence_relations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_id BIGINT NOT NULL COMMENT 'Record ID',
    related_record_id BIGINT NOT NULL COMMENT 'Related record ID',
    relation_type VARCHAR(50) COMMENT 'Relation type',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_record_id (record_id),
    INDEX idx_related_record_id (related_record_id),
    FOREIGN KEY (record_id) REFERENCES intelligence_records(id) ON DELETE CASCADE,
    FOREIGN KEY (related_record_id) REFERENCES intelligence_records(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
