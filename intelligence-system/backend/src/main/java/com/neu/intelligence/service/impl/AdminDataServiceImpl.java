package com.neu.intelligence.service.impl;

import com.neu.intelligence.dto.AdminDataDTO;
import com.neu.intelligence.service.AdminDataService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AdminDataServiceImpl implements AdminDataService {
    private static final Set<String> RESOURCES = Set.of(
            "records", "items", "entities", "attachments", "relations");

    private final JdbcTemplate jdbcTemplate;

    public AdminDataServiceImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Map<String, Long> getCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("records", count("intelligence_records"));
        counts.put("items", count("intelligence_items"));
        counts.put("entities", count("entities"));
        counts.put("attachments", count("intelligence_attachments"));
        counts.put("relations", count("entity_relations"));
        return counts;
    }

    @Override
    public AdminDataDTO list(String resource, String keyword) {
        validateResource(resource);
        String value = keyword == null ? "" : keyword.trim();
        String like = "%" + value + "%";
        String sql = switch (resource) {
            case "records" -> "SELECT id, source_file AS sourceFile, summary, persons, time_value AS timeValue, "
                    + "location, event, document_type AS documentType, parse_status AS parseStatus, "
                    + "parser_version AS parserVersion, created_at AS createdAt FROM intelligence_records "
                    + "WHERE source_file LIKE ? OR COALESCE(summary, '') LIKE ? OR COALESCE(event, '') LIKE ? "
                    + "OR COALESCE(persons, '') LIKE ? OR COALESCE(location, '') LIKE ? OR COALESCE(time_value, '') LIKE ? "
                    + "ORDER BY id DESC LIMIT 500";
            case "items" -> "SELECT id, record_id AS recordId, item_order AS itemOrder, summary, persons, "
                    + "time_value AS timeValue, location, event, source_locator AS sourceLocator FROM intelligence_items "
                    + "WHERE COALESCE(summary, '') LIKE ? OR COALESCE(event, '') LIKE ? OR COALESCE(persons, '') LIKE ? "
                    + "OR COALESCE(location, '') LIKE ? OR COALESCE(time_value, '') LIKE ? OR CAST(record_id AS CHAR) LIKE ? "
                    + "ORDER BY id DESC LIMIT 500";
            case "entities" -> "SELECT e.id, e.name, e.type, e.frequency, e.last_seen AS lastSeen, "
                    + "CASE WHEN EXISTS (SELECT 1 FROM record_entity_rel rer WHERE rer.entity_id = e.id) "
                    + "OR EXISTS (SELECT 1 FROM intelligence_item_entities iie WHERE iie.name = e.name AND iie.type = e.type) "
                    + "THEN 0 ELSE 1 END AS orphaned FROM entities e "
                    + "WHERE name LIKE ? OR type LIKE ? OR CAST(id AS CHAR) LIKE ? OR CAST(frequency AS CHAR) LIKE ? "
                    + "OR name LIKE ? OR type LIKE ? ORDER BY frequency DESC, id DESC LIMIT 500";
            case "attachments" -> "SELECT id, record_id AS recordId, item_id AS itemId, type, file_name AS fileName, "
                    + "related_entity AS relatedEntity, source_locator AS sourceLocator, created_at AS createdAt FROM intelligence_attachments "
                    + "WHERE file_name LIKE ? OR type LIKE ? OR COALESCE(related_entity, '') LIKE ? "
                    + "OR CAST(record_id AS CHAR) LIKE ? OR CAST(COALESCE(item_id, 0) AS CHAR) LIKE ? OR CAST(id AS CHAR) LIKE ? "
                    + "ORDER BY id DESC LIMIT 500";
            case "relations" -> "SELECT er.id, ef.name AS fromName, et.name AS toName, "
                    + "er.relation_type AS relationType, er.confidence, er.evidence_count AS evidenceCount, "
                    + "er.record_id AS recordId FROM entity_relations er "
                    + "JOIN entities ef ON ef.id = er.entity_id_from JOIN entities et ON et.id = er.entity_id_to "
                    + "WHERE ef.name LIKE ? OR et.name LIKE ? OR er.relation_type LIKE ? "
                    + "OR COALESCE(er.evidence, '') LIKE ? OR CAST(er.id AS CHAR) LIKE ? OR CAST(COALESCE(er.record_id, 0) AS CHAR) LIKE ? "
                    + "ORDER BY er.id DESC LIMIT 500";
            default -> throw new IllegalArgumentException("Unsupported resource: " + resource);
        };

        AdminDataDTO result = new AdminDataDTO();
        result.setResource(resource);
        result.setTotal(getCounts().get(resource));
        result.setRows(jdbcTemplate.queryForList(sql, like, like, like, like, like, like));
        return result;
    }

    @Override
    @Transactional
    public int delete(String resource, List<Long> ids) {
        validateResource(resource);
        if (ids == null || ids.isEmpty()) return 0;
        if (ids.size() > 200) throw new IllegalArgumentException("A maximum of 200 rows can be deleted at once");

        int deleted = 0;
        for (Long id : ids.stream().distinct().toList()) {
            if (id == null || id <= 0) continue;
            deleted += deleteOne(resource, id);
        }
        return deleted;
    }

    private int deleteOne(String resource, Long id) {
        return switch (resource) {
            case "records" -> deleteRecord(id);
            case "items" -> jdbcTemplate.update("DELETE FROM intelligence_items WHERE id = ?", id);
            case "entities" -> deleteEntity(id);
            case "attachments" -> deleteAttachment(id);
            case "relations" -> jdbcTemplate.update("DELETE FROM entity_relations WHERE id = ?", id);
            default -> 0;
        };
    }

    private int deleteRecord(Long id) {
        List<String> files = new ArrayList<>();
        files.addAll(jdbcTemplate.query("SELECT document_path FROM intelligence_records WHERE id = ?",
                (rs, rowNum) -> rs.getString(1), id));
        files.addAll(jdbcTemplate.query("SELECT file_path FROM intelligence_attachments WHERE record_id = ?",
                (rs, rowNum) -> rs.getString(1), id));
        int deleted = jdbcTemplate.update("DELETE FROM intelligence_records WHERE id = ?", id);
        if (deleted > 0) {
            files.forEach(this::deleteFileQuietly);
            deleteOrphanedEntities();
        }
        return deleted;
    }

    private void deleteOrphanedEntities() {
        jdbcTemplate.update("DELETE FROM entities WHERE NOT EXISTS ("
                + "SELECT 1 FROM record_entity_rel rer WHERE rer.entity_id = entities.id) "
                + "AND NOT EXISTS (SELECT 1 FROM intelligence_item_entities iie "
                + "WHERE iie.name = entities.name AND iie.type = entities.type)");
    }

    private int deleteEntity(Long id) {
        List<Map<String, Object>> entity = jdbcTemplate.queryForList(
                "SELECT name, type FROM entities WHERE id = ?", id);
        if (entity.isEmpty()) return 0;
        jdbcTemplate.update("DELETE FROM intelligence_item_entities WHERE name = ? AND type = ?",
                entity.get(0).get("name"), entity.get(0).get("type"));
        return jdbcTemplate.update("DELETE FROM entities WHERE id = ?", id);
    }

    private int deleteAttachment(Long id) {
        List<String> paths = jdbcTemplate.query("SELECT file_path FROM intelligence_attachments WHERE id = ?",
                (rs, rowNum) -> rs.getString(1), id);
        int deleted = jdbcTemplate.update("DELETE FROM intelligence_attachments WHERE id = ?", id);
        if (deleted > 0) paths.forEach(this::deleteFileQuietly);
        return deleted;
    }

    private void deleteFileQuietly(String value) {
        if (value == null || value.isBlank()) return;
        try {
            Path path = Paths.get(value).toAbsolutePath().normalize();
            Files.deleteIfExists(path);
        } catch (Exception ignored) {
            // Database deletion remains authoritative; orphan cleanup can be retried separately.
        }
    }

    private long count(String table) {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return count == null ? 0 : count;
    }

    private void validateResource(String resource) {
        if (!RESOURCES.contains(resource)) {
            throw new IllegalArgumentException("Unsupported data resource: " + resource);
        }
    }
}
