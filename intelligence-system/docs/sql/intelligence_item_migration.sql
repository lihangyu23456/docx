USE intelligence_db;

SET @event_detail_exists = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'intelligence_records' AND column_name = 'event_detail'
);
SET @event_detail_sql = IF(@event_detail_exists = 0,
    'ALTER TABLE intelligence_records ADD COLUMN event_detail TEXT NULL AFTER event', 'SELECT 1');
PREPARE event_detail_stmt FROM @event_detail_sql;
EXECUTE event_detail_stmt;
DEALLOCATE PREPARE event_detail_stmt;

SET @summary_exists = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'intelligence_records' AND column_name = 'summary'
);
SET @summary_sql = IF(@summary_exists = 0,
    'ALTER TABLE intelligence_records ADD COLUMN summary VARCHAR(1000) NULL AFTER event_detail', 'SELECT 1');
PREPARE summary_stmt FROM @summary_sql;
EXECUTE summary_stmt;
DEALLOCATE PREPARE summary_stmt;

CREATE TABLE IF NOT EXISTS intelligence_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_id BIGINT NOT NULL,
    item_order INT NOT NULL DEFAULT 1,
    persons VARCHAR(2000) DEFAULT NULL,
    time_value VARCHAR(255) DEFAULT NULL,
    location VARCHAR(500) DEFAULT NULL,
    event VARCHAR(1000) NOT NULL,
    event_detail TEXT,
    summary VARCHAR(1000),
    evidence TEXT,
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

SET @item_column_exists = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'intelligence_attachments' AND column_name = 'item_id'
);
SET @item_column_sql = IF(@item_column_exists = 0,
    'ALTER TABLE intelligence_attachments ADD COLUMN item_id BIGINT NULL AFTER record_id', 'SELECT 1');
PREPARE item_column_stmt FROM @item_column_sql;
EXECUTE item_column_stmt;
DEALLOCATE PREPARE item_column_stmt;

SET @item_index_exists = (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'intelligence_attachments'
      AND index_name = 'idx_item_id'
);
SET @item_index_sql = IF(@item_index_exists = 0,
    'CREATE INDEX idx_item_id ON intelligence_attachments(item_id)',
    'SELECT 1');
PREPARE item_index_stmt FROM @item_index_sql;
EXECUTE item_index_stmt;
DEALLOCATE PREPARE item_index_stmt;

SET @item_fk_exists = (
    SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE constraint_schema = DATABASE()
      AND table_name = 'intelligence_attachments'
      AND constraint_name = 'fk_attachment_item'
);
SET @item_fk_sql = IF(@item_fk_exists = 0,
    'ALTER TABLE intelligence_attachments ADD CONSTRAINT fk_attachment_item FOREIGN KEY (item_id) REFERENCES intelligence_items(id) ON DELETE SET NULL',
    'SELECT 1');
PREPARE item_fk_stmt FROM @item_fk_sql;
EXECUTE item_fk_stmt;
DEALLOCATE PREPARE item_fk_stmt;

INSERT INTO intelligence_items
    (record_id, item_order, persons, time_value, location, event, event_detail, summary, evidence)
SELECT r.id, 1, r.persons, r.time_value, r.location,
       COALESCE(NULLIF(r.event, ''), '未提取事件'), r.event_detail,
       COALESCE(NULLIF(r.summary, ''), r.event), r.raw_text
FROM intelligence_records r
WHERE NOT EXISTS (SELECT 1 FROM intelligence_items i WHERE i.record_id = r.id);

INSERT IGNORE INTO intelligence_item_entities (item_id, name, type)
SELECT i.id, e.name, e.type
FROM intelligence_items i
JOIN record_entity_rel rer ON rer.record_id = i.record_id
JOIN entities e ON e.id = rer.entity_id
WHERE e.type <> 'person'
   OR (JSON_VALID(i.persons) AND JSON_CONTAINS(i.persons, JSON_QUOTE(e.name)));

-- Earlier versions mixed countries into person entities. The item persons JSON is authoritative.
DELETE iie
FROM intelligence_item_entities iie
JOIN intelligence_items i ON i.id = iie.item_id
WHERE iie.type = 'person'
  AND JSON_VALID(i.persons)
  AND NOT JSON_CONTAINS(i.persons, JSON_QUOTE(iie.name));
