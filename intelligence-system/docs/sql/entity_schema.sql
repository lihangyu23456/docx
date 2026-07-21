-- Entity System Database Schema
-- Run this script to create tables for entity deduplication and intelligence linking

USE intelligence_db;

-- Entities Table - Unified entity management
CREATE TABLE IF NOT EXISTS entities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    type ENUM('person', 'location', 'time', 'country', 'organization') NOT NULL,
    frequency INT DEFAULT 1 COMMENT 'Occurrence frequency',
    first_seen DATETIME DEFAULT CURRENT_TIMESTAMP,
    last_seen DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_name_type (name, type),
    INDEX idx_type (type),
    INDEX idx_frequency (frequency DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Record Entity Relation Table - Links records to entities
CREATE TABLE IF NOT EXISTS record_entity_rel (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_id BIGINT NOT NULL,
    entity_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_record_entity (record_id, entity_id),
    FOREIGN KEY (record_id) REFERENCES intelligence_records(id) ON DELETE CASCADE,
    FOREIGN KEY (entity_id) REFERENCES entities(id) ON DELETE CASCADE,
    INDEX idx_entity_id (entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Entity Relations Table - AI-inferred relationships between entities
CREATE TABLE IF NOT EXISTS entity_relations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_id_from BIGINT NOT NULL,
    entity_id_to BIGINT NOT NULL,
    relation_type VARCHAR(50) NOT NULL COMMENT 'mentions|opposes|targets|allies_with|located_in|part_of|causes|responds_to|belongs_to|related_to',
    evidence TEXT COMMENT 'AI-inferred evidence text',
    confidence DECIMAL(5,4) COMMENT 'Confidence score 0-1',
    evidence_count INT DEFAULT 1 COMMENT 'Number of evidence supporting this relation',
    record_id BIGINT COMMENT 'Source intelligence record ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (entity_id_from) REFERENCES entities(id) ON DELETE CASCADE,
    FOREIGN KEY (entity_id_to) REFERENCES entities(id) ON DELETE CASCADE,
    FOREIGN KEY (record_id) REFERENCES intelligence_records(id) ON DELETE SET NULL,
    INDEX idx_entity_from (entity_id_from),
    INDEX idx_entity_to (entity_id_to),
    INDEX idx_relation_type (relation_type),
    INDEX idx_evidence_count (evidence_count DESC),
    INDEX idx_confidence (confidence DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Add comments for relation types reference:
-- opposes: Entity A opposes/conflicts with Entity B (e.g., Iran opposes USA)
-- allies_with: Entity A is allied with Entity B (e.g., USA allies with Israel)
-- mentions: Entity A mentions Entity B in text
-- targets: Entity A targets Entity B (e.g., USA targets Iran)
-- located_in: Entity A is located in Entity B (e.g., Persian Gulf located in Gulf region)
-- part_of: Entity A is part of Entity B (e.g., Ministry of Foreign Affairs part of Iran)
-- belongs_to: Entity A belongs to Entity B (e.g., Person belongs to Organization)
-- causes: Entity A causes Entity B (e.g., Sanctions cause tension)
-- responds_to: Entity A responds to Entity B (e.g., Iran responds to USA)
-- belongs_to: Entity A reports to Entity B (e.g., Person reports to Supervisor)
-- related_to: General related connection (used when confidence is low)
