package com.neu.intelligence.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neu.intelligence.dto.AttachmentDTO;
import com.neu.intelligence.dto.IntelligenceItemDTO;
import com.neu.intelligence.dto.RelatedEntityDTO;
import com.neu.intelligence.entity.IntelligenceAttachment;
import com.neu.intelligence.entity.IntelligenceItem;
import com.neu.intelligence.entity.IntelligenceRecord;
import com.neu.intelligence.mapper.IntelligenceAttachmentMapper;
import com.neu.intelligence.mapper.IntelligenceItemMapper;
import com.neu.intelligence.mapper.IntelligenceRecordMapper;
import com.neu.intelligence.service.IntelligenceItemService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class IntelligenceItemServiceImpl implements IntelligenceItemService {
    private final IntelligenceItemMapper itemMapper;
    private final IntelligenceRecordMapper recordMapper;
    private final IntelligenceAttachmentMapper attachmentMapper;
    private final ObjectMapper objectMapper;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    public IntelligenceItemServiceImpl(IntelligenceItemMapper itemMapper,
                                       IntelligenceRecordMapper recordMapper,
                                       IntelligenceAttachmentMapper attachmentMapper,
                                       ObjectMapper objectMapper) {
        this.itemMapper = itemMapper;
        this.recordMapper = recordMapper;
        this.attachmentMapper = attachmentMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<IntelligenceItemDTO> search(String keyword, String type) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        String normalizedType = normalizeType(type);
        List<IntelligenceItemDTO> results = new ArrayList<>();
        for (IntelligenceItem item : itemMapper.search(normalizedKeyword, normalizedType, 100)) {
            results.add(toDto(item, normalizedKeyword, false));
        }
        return results;
    }

    @Override
    public IntelligenceItemDTO getDetail(Long itemId) {
        IntelligenceItem item = itemMapper.selectById(itemId);
        return item == null ? null : toDto(item, null, true);
    }

    @Override
    public List<IntelligenceItemDTO> listByRecordId(Long recordId) {
        QueryWrapper<IntelligenceItem> query = new QueryWrapper<>();
        query.eq("record_id", recordId).orderByAsc("item_order", "id");
        List<IntelligenceItemDTO> results = new ArrayList<>();
        for (IntelligenceItem item : itemMapper.selectList(query)) {
            results.add(toDto(item, null, false));
        }
        return results;
    }

    private IntelligenceItemDTO toDto(IntelligenceItem item, String keyword, boolean includeAttachments) {
        IntelligenceItemDTO dto = new IntelligenceItemDTO();
        dto.setId(item.getId());
        dto.setRecordId(item.getRecordId());
        dto.setItemOrder(item.getItemOrder());
        dto.setPersons(parsePersons(item.getPersons()));
        dto.setTimeValue(item.getTimeValue());
        dto.setLocation(item.getLocation());
        dto.setEvent(item.getEvent());
        dto.setEventDetail(item.getEventDetail());
        dto.setSummary(item.getSummary());
        dto.setEvidence(item.getEvidence());
        dto.setSourceLocator(item.getSourceLocator());
        dto.setMatchedField(resolveMatchedField(item, keyword));

        IntelligenceRecord record = recordMapper.selectById(item.getRecordId());
        dto.setSourceFile(record == null ? null : record.getSourceFile());
        dto.setDocumentType(record == null ? null : record.getDocumentType());
        dto.setParseStatus(record == null ? null : record.getParseStatus());
        dto.setRelatedEntities(loadEntities(item.getId()));
        if (includeAttachments) {
            dto.setAttachments(loadAttachments(item));
        }
        return dto;
    }

    private List<RelatedEntityDTO> loadEntities(Long itemId) {
        List<RelatedEntityDTO> entities = new ArrayList<>();
        for (Map<String, Object> row : itemMapper.findEntities(itemId)) {
            entities.add(new RelatedEntityDTO((String) row.get("name"), (String) row.get("type"), null));
        }
        return entities;
    }

    private List<AttachmentDTO> loadAttachments(IntelligenceItem item) {
        QueryWrapper<IntelligenceAttachment> query = new QueryWrapper<>();
        query.eq("item_id", item.getId());
        if (item.getItemOrder() != null && item.getItemOrder() == 1) {
            query.or(w -> w.eq("record_id", item.getRecordId()).isNull("item_id"));
        }
        List<AttachmentDTO> results = new ArrayList<>();
        for (IntelligenceAttachment attachment : attachmentMapper.selectList(query)) {
            AttachmentDTO dto = new AttachmentDTO();
            dto.setId(attachment.getId());
            dto.setItemId(attachment.getItemId());
            dto.setType(attachment.getType());
            dto.setFileName(attachment.getFileName());
            dto.setRelatedEntity(attachment.getRelatedEntity());
            dto.setSourceLocator(attachment.getSourceLocator());
            dto.setFileUrl(contextPath + "/api/intelligence/attachment/" + attachment.getId() + "/view");
            results.add(dto);
        }
        return results;
    }

    private List<String> parsePersons(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private String resolveMatchedField(IntelligenceItem item, String keyword) {
        if (keyword == null || keyword.isBlank()) return null;
        if (contains(item.getPersons(), keyword)) return "人物";
        for (Map<String, Object> entity : itemMapper.findEntities(item.getId())) {
            if (contains((String) entity.get("name"), keyword)) return entityTypeLabel((String) entity.get("type"));
        }
        if (contains(item.getLocation(), keyword)) return "地点";
        if (contains(item.getTimeValue(), keyword)) return "时间";
        if (contains(item.getSummary(), keyword)) return "摘要";
        if (contains(item.getEvent(), keyword) || contains(item.getEventDetail(), keyword)) return "事件";
        return contains(item.getEvidence(), keyword) ? "原文证据" : "相关内容";
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.contains(keyword);
    }

    private String normalizeType(String type) {
        if (type == null || type.isBlank() || "all".equalsIgnoreCase(type)) return null;
        return switch (type.toLowerCase()) {
            case "person", "location", "time", "country", "organization" -> type.toLowerCase();
            default -> null;
        };
    }

    private String entityTypeLabel(String type) {
        if (type == null) return "实体";
        return switch (type) {
            case "person" -> "人物";
            case "location" -> "地点";
            case "time" -> "时间";
            case "country" -> "国家";
            case "organization" -> "组织";
            default -> "实体";
        };
    }
}
