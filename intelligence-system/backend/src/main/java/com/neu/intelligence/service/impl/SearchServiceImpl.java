package com.neu.intelligence.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neu.intelligence.dto.RelatedEntityDTO;
import com.neu.intelligence.dto.SearchResultDTO;
import com.neu.intelligence.entity.IntelligenceRecord;
import com.neu.intelligence.mapper.EntityMapper;
import com.neu.intelligence.mapper.IntelligenceAttachmentMapper;
import com.neu.intelligence.mapper.IntelligenceRecordMapper;
import com.neu.intelligence.mapper.RecordEntityRelMapper;
import com.neu.intelligence.service.SearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SearchServiceImpl implements SearchService {

    @Autowired
    private IntelligenceRecordMapper recordMapper;

    @Autowired
    private IntelligenceAttachmentMapper attachmentMapper;

    @Autowired
    private RecordEntityRelMapper recordEntityRelMapper;

    @Autowired
    private EntityMapper entityMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public List<SearchResultDTO> search(String keyword) {
        List<IntelligenceRecord> records = new ArrayList<>();
        Set<Long> seenIds = new HashSet<>();

        List<IntelligenceRecord> directMatches = findRecordsByContent(keyword);
        for (IntelligenceRecord r : directMatches) {
            if (seenIds.add(r.getId())) records.add(r);
        }

        List<Long> entityRecordIds = findRecordIdsByEntityKeyword(keyword);
        if (!entityRecordIds.isEmpty()) {
            QueryWrapper<IntelligenceRecord> wrapper = new QueryWrapper<>();
            wrapper.in("id", entityRecordIds).orderByDesc("created_at");
            List<IntelligenceRecord> entityRecords = recordMapper.selectList(wrapper);
            for (IntelligenceRecord r : entityRecords) {
                if (seenIds.add(r.getId())) records.add(r);
            }
        }

        if (records.size() > 50) {
            records = records.subList(0, 50);
        }

        return convertToSearchResults(records, keyword);
    }

    @Override
    public List<SearchResultDTO> searchByEntity(String entityType, String entityValue) {
        QueryWrapper<IntelligenceRecord> wrapper = new QueryWrapper<>();

        switch (entityType.toLowerCase()) {
            case "person":
                wrapper.like("persons", entityValue);
                break;
            case "location":
                wrapper.like("location", entityValue);
                break;
            case "time":
                wrapper.like("time_value", entityValue);
                break;
            default:
                wrapper.like("event", entityValue);
        }

        wrapper.orderByDesc("created_at").last("LIMIT 50");
        List<IntelligenceRecord> records = recordMapper.selectList(wrapper);
        return convertToSearchResults(records, entityValue);
    }

    private List<IntelligenceRecord> findRecordsByContent(String keyword) {
        QueryWrapper<IntelligenceRecord> wrapper = new QueryWrapper<>();
        wrapper.like("persons", keyword).or()
                .like("location", keyword).or()
                .like("time_value", keyword).or()
                .like("event", keyword).or()
                .like("raw_text", keyword)
                .orderByDesc("created_at")
                .last("LIMIT 50");
        return recordMapper.selectList(wrapper);
    }

    private List<Long> findRecordIdsByEntityKeyword(String keyword) {
        try {
            List<com.neu.intelligence.entity.Entity> entities = entityMapper.searchByKeyword(keyword);
            if (entities.isEmpty()) return Collections.emptyList();

            List<Long> recordIds = new ArrayList<>();
            for (com.neu.intelligence.entity.Entity entity : entities) {
                List<Long> ids = recordEntityRelMapper.findRecordIdsByEntityId(entity.getId());
                recordIds.addAll(ids);
            }
            return recordIds;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<SearchResultDTO> convertToSearchResults(List<IntelligenceRecord> records, String keyword) {
        List<SearchResultDTO> results = new ArrayList<>();
        if (records.isEmpty()) return results;

        List<Long> recordIds = records.stream().map(IntelligenceRecord::getId).collect(Collectors.toList());

        Map<Long, Integer> attachmentCountMap = loadAttachmentCounts(recordIds);
        Map<Long, List<RelatedEntityDTO>> entityMap = loadEntityInfo(recordIds);

        for (IntelligenceRecord record : records) {
            SearchResultDTO dto = new SearchResultDTO();
            dto.setId(record.getId());
            dto.setSourceFile(record.getSourceFile());
            dto.setTimeValue(record.getTimeValue());
            dto.setLocation(record.getLocation());
            dto.setEvent(record.getEvent());
            dto.setCreatedAt(record.getCreatedAt());
            dto.setAttachmentCount(attachmentCountMap.getOrDefault(record.getId(), 0));
            dto.setRelatedEntities(entityMap.getOrDefault(record.getId(), Collections.emptyList()));

            List<String> persons = parsePersons(record.getPersons(), keyword);
            dto.setPersons(persons);

            dto.setHighlightText(buildHighlight(record, keyword, persons));

            results.add(dto);
        }

        return results;
    }

    private Map<Long, Integer> loadAttachmentCounts(List<Long> recordIds) {
        try {
            List<Map<String, Object>> rows = attachmentMapper.countByRecordIds(recordIds);
            Map<Long, Integer> map = new HashMap<>();
            for (Map<String, Object> row : rows) {
                Long recordId = ((Number) row.get("record_id")).longValue();
                Integer cnt = ((Number) row.get("cnt")).intValue();
                map.put(recordId, cnt);
            }
            return map;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    private Map<Long, List<RelatedEntityDTO>> loadEntityInfo(List<Long> recordIds) {
        try {
            List<Map<String, Object>> rows = recordEntityRelMapper.findEntityInfoByRecordIds(recordIds);
            Map<Long, List<RelatedEntityDTO>> map = new HashMap<>();
            for (Map<String, Object> row : rows) {
                Long recordId = ((Number) row.get("record_id")).longValue();
                String entityName = (String) row.get("entity_name");
                String entityType = (String) row.get("entity_type");
                map.computeIfAbsent(recordId, k -> new ArrayList<>())
                        .add(new RelatedEntityDTO(entityName, entityType, null));
            }
            return map;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    private List<String> parsePersons(String personsJson, String keyword) {
        List<String> persons = new ArrayList<>();
        try {
            if (personsJson != null && !personsJson.isEmpty()) {
                persons = objectMapper.readValue(personsJson, ArrayList.class);
            }
        } catch (Exception e) {
            if (personsJson != null && personsJson.contains(keyword)) {
                persons.add(keyword);
            }
        }
        return persons;
    }

    private String buildHighlight(IntelligenceRecord record, String keyword, List<String> persons) {
        StringBuilder sb = new StringBuilder();

        if (persons != null && persons.contains(keyword)) {
            sb.append("匹配人员: ").append(keyword).append("; ");
        }
        if (record.getLocation() != null && record.getLocation().contains(keyword)) {
            sb.append("匹配地点: ").append(record.getLocation()).append("; ");
        }
        if (record.getTimeValue() != null && record.getTimeValue().contains(keyword)) {
            sb.append("匹配时间: ").append(record.getTimeValue()).append("; ");
        }
        if (record.getEvent() != null && record.getEvent().contains(keyword)) {
            sb.append("匹配事件: ").append(record.getEvent()).append("; ");
        }
        if (sb.length() > 0) {
            return sb.toString();
        }
        return record.getRawText() != null && record.getRawText().length() > 100
                ? record.getRawText().substring(0, 100) + "..."
                : record.getRawText();
    }
}
