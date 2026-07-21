USE intelligence_db;

-- Correct country names that were written as people by the former fallback extractor.
UPDATE entities
SET type = 'country'
WHERE type = 'person' AND name IN ('中国', '美国', '俄罗斯', '英国', '法国', '德国', '日本', '韩国',
    '朝鲜', '印度', '巴基斯坦', '伊朗', '伊拉克', '以色列', '土耳其', '叙利亚', '乌克兰',
    '加拿大', '澳大利亚', '巴西', '沙特阿拉伯', '阿联酋', '卡塔尔', '埃及');

-- Remove country values from the authoritative person arrays.
UPDATE intelligence_items
SET persons = JSON_ARRAY()
WHERE JSON_VALID(persons)
  AND JSON_LENGTH(persons) = 1
  AND JSON_UNQUOTE(JSON_EXTRACT(persons, '$[0]')) IN
      ('中国', '美国', '俄罗斯', '英国', '法国', '德国', '日本', '韩国', '朝鲜', '印度', '巴基斯坦',
       '伊朗', '伊拉克', '以色列', '土耳其', '叙利亚', '乌克兰', '加拿大', '澳大利亚', '巴西');

UPDATE intelligence_records
SET persons = JSON_ARRAY()
WHERE JSON_VALID(persons)
  AND JSON_LENGTH(persons) = 1
  AND JSON_UNQUOTE(JSON_EXTRACT(persons, '$[0]')) IN
      ('中国', '美国', '俄罗斯', '英国', '法国', '德国', '日本', '韩国', '朝鲜', '印度', '巴基斯坦',
       '伊朗', '伊拉克', '以色列', '土耳其', '叙利亚', '乌克兰', '加拿大', '澳大利亚', '巴西');

DELETE iie
FROM intelligence_item_entities iie
JOIN intelligence_items i ON i.id = iie.item_id
WHERE iie.type = 'person'
  AND JSON_VALID(i.persons)
  AND NOT JSON_CONTAINS(i.persons, JSON_QUOTE(iie.name));

-- The former regex produced many semicolon-separated sentence fragments as one location.
DELETE iie
FROM intelligence_item_entities iie
JOIN intelligence_items i ON i.id = iie.item_id
WHERE iie.type = 'location'
  AND (LENGTH(i.location) - LENGTH(REPLACE(i.location, ';', ''))) >= 5;

UPDATE intelligence_items
SET location = NULL
WHERE (LENGTH(location) - LENGTH(REPLACE(location, ';', ''))) >= 5;

UPDATE intelligence_records r
JOIN intelligence_items i ON i.record_id = r.id
SET r.location = NULL
WHERE i.location IS NULL
  AND (LENGTH(r.location) - LENGTH(REPLACE(r.location, ';', ''))) >= 5;

-- Recover common relative time expressions from the stored evidence.
UPDATE intelligence_items
SET time_value = CONCAT_WS('; ',
        CASE WHEN evidence LIKE '%当地时间16日%' THEN '当地时间16日' END,
        CASE WHEN evidence LIKE '%过去数日%' THEN '过去数日' END)
WHERE (time_value IS NULL OR time_value = '')
  AND (evidence LIKE '%当地时间16日%' OR evidence LIKE '%过去数日%');

UPDATE intelligence_records r
JOIN intelligence_items i ON i.record_id = r.id AND i.item_order = 1
SET r.time_value = i.time_value
WHERE (r.time_value IS NULL OR r.time_value = '') AND i.time_value IS NOT NULL;

INSERT IGNORE INTO intelligence_item_entities (item_id, name, type)
SELECT id, '当地时间16日', 'time'
FROM intelligence_items
WHERE evidence LIKE '%当地时间16日%';

INSERT IGNORE INTO intelligence_item_entities (item_id, name, type)
SELECT id, '过去数日', 'time'
FROM intelligence_items
WHERE evidence LIKE '%过去数日%';

-- Link country entities to items when the country is explicitly present in the evidence.
INSERT IGNORE INTO intelligence_item_entities (item_id, name, type)
SELECT i.id, e.name, 'country'
FROM intelligence_items i
JOIN entities e ON e.type = 'country' AND i.evidence LIKE CONCAT('%', e.name, '%');

INSERT IGNORE INTO intelligence_item_entities (item_id, name, type)
SELECT i.id, e.name, 'organization'
FROM intelligence_items i
JOIN entities e ON e.type = 'organization' AND i.evidence LIKE CONCAT('%', e.name, '%');

UPDATE entities e
SET frequency = (SELECT COUNT(DISTINCT rer.record_id) FROM record_entity_rel rer WHERE rer.entity_id = e.id);
