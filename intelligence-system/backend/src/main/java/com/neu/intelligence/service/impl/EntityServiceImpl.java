package com.neu.intelligence.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neu.intelligence.dto.EntityDetailDTO;
import com.neu.intelligence.dto.EntityDetailDTO.RelatedEntityDTO;
import com.neu.intelligence.dto.EntityDetailDTO.RecordSummaryDTO;
import com.neu.intelligence.dto.EntityGraphDTO;
import com.neu.intelligence.dto.EntityGraphDTO.GraphEdge;
import com.neu.intelligence.dto.EntityGraphDTO.GraphNode;
import com.neu.intelligence.entity.Entity;
import com.neu.intelligence.entity.EntityRelation;
import com.neu.intelligence.entity.IntelligenceAttachment;
import com.neu.intelligence.entity.IntelligenceRecord;
import com.neu.intelligence.mapper.EntityMapper;
import com.neu.intelligence.mapper.EntityRelationMapper;
import com.neu.intelligence.mapper.IntelligenceAttachmentMapper;
import com.neu.intelligence.mapper.IntelligenceRecordMapper;
import com.neu.intelligence.mapper.RecordEntityRelMapper;
import com.neu.intelligence.service.EntityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class EntityServiceImpl implements EntityService {

    private static final Logger log = LoggerFactory.getLogger(EntityServiceImpl.class);

    @Autowired
    private EntityMapper entityMapper;

    @Autowired
    private EntityRelationMapper relationMapper;

    @Autowired
    private RecordEntityRelMapper recordEntityRelMapper;

    @Autowired
    private IntelligenceRecordMapper recordMapper;

    @Autowired
    private IntelligenceAttachmentMapper attachmentMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public EntityDetailDTO getEntityDetail(Long entityId) {
        Entity entity = entityMapper.selectById(entityId);
        if (entity == null) {
            return null;
        }

        EntityDetailDTO dto = new EntityDetailDTO();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setType(entity.getType());
        dto.setFrequency(entity.getFrequency());
        dto.setFirstSeen(entity.getFirstSeen() != null ? entity.getFirstSeen().format(DATE_FORMATTER) : null);
        dto.setLastSeen(entity.getLastSeen() != null ? entity.getLastSeen().format(DATE_FORMATTER) : null);

        List<RelatedEntityDTO> level1Entities = new ArrayList<>();
        List<EntityRelation> relations = relationMapper.findByEntityIdWithLimit(entityId, 50);

        Set<Long> relatedEntityIds = new HashSet<>();
        for (EntityRelation rel : relations) {
            Long relatedId = rel.getEntityIdFrom().equals(entityId) ? rel.getEntityIdTo() : rel.getEntityIdFrom();
            if (relatedEntityIds.contains(relatedId)) {
                continue;
            }
            relatedEntityIds.add(relatedId);

            Entity related = entityMapper.selectById(relatedId);
            if (related == null) continue;

            RelatedEntityDTO relatedDto = new RelatedEntityDTO();
            relatedDto.setId(related.getId());
            relatedDto.setName(related.getName());
            relatedDto.setType(related.getType());
            relatedDto.setRelationType(rel.getRelationType());
            relatedDto.setEvidence(rel.getEvidence());
            relatedDto.setConfidence(rel.getConfidence());
            relatedDto.setEvidenceCount(rel.getEvidenceCount());
            relatedDto.setRecordCount(recordEntityRelMapper.countRecordsByEntityId(relatedId));
            level1Entities.add(relatedDto);
        }

        dto.setLevel1Entities(level1Entities);

        List<Long> recordIds = recordEntityRelMapper.findRecordIdsByEntityId(entityId);
        List<RecordSummaryDTO> records = new ArrayList<>();
        for (Long recordId : recordIds) {
            IntelligenceRecord record = recordMapper.selectById(recordId);
            if (record == null) continue;

            RecordSummaryDTO recordDto = new RecordSummaryDTO();
            recordDto.setId(record.getId());
            recordDto.setSourceFile(record.getSourceFile());
            recordDto.setEvent(record.getEvent());

            QueryWrapper<IntelligenceAttachment> attWrapper = new QueryWrapper<>();
            attWrapper.eq("record_id", recordId);
            recordDto.setAttachmentCount(Long.valueOf(attachmentMapper.selectCount(attWrapper)).intValue());

            records.add(recordDto);
        }
        dto.setRelatedRecords(records);

        return dto;
    }

    @Override
    public EntityGraphDTO getEntityGraph(Long entityId, int depth, String relationType) {
        if (depth <= 0 || depth > 5) {
            depth = 5;
        }

        Entity centerEntity = entityMapper.selectById(entityId);
        if (centerEntity == null) {
            return null;
        }

        List<GraphNode> nodes = new ArrayList<>();
        List<GraphEdge> edges = new ArrayList<>();
        Set<Long> visitedEntities = new HashSet<>();
        Set<Long> visitedRelations = new HashSet<>();

        Map<Long, Integer> entityLevel = new HashMap<>();

        GraphNode centerNode = new GraphNode();
        centerNode.setId(centerEntity.getId());
        centerNode.setName(centerEntity.getName());
        centerNode.setType(centerEntity.getType());
        centerNode.setFrequency(centerEntity.getFrequency());
        centerNode.setLevel(0);
        centerNode.setSymbol("circle");
        nodes.add(centerNode);
        visitedEntities.add(entityId);
        entityLevel.put(entityId, 0);

        Queue<Long> queue = new LinkedList<>();
        queue.add(entityId);

        while (!queue.isEmpty()) {
            Long currentId = queue.poll();
            int currentLevel = entityLevel.get(currentId);

            if (currentLevel >= depth) {
                continue;
            }

            List<EntityRelation> relations;
            if (relationType != null && !relationType.isEmpty()) {
                relations = relationMapper.findByEntityIdAndType(currentId, relationType);
            } else {
                relations = relationMapper.findByEntityIdWithLimit(currentId, 20);
            }

            for (EntityRelation rel : relations) {
                Long neighborId = rel.getEntityIdFrom().equals(currentId) ? rel.getEntityIdTo() : rel.getEntityIdFrom();

                if (!visitedRelations.contains(rel.getId())) {
                    visitedRelations.add(rel.getId());

                    GraphEdge edge = new GraphEdge();
                    edge.setId(rel.getId());
                    edge.setSource(rel.getEntityIdFrom());
                    edge.setTarget(rel.getEntityIdTo());
                    edge.setRelationType(rel.getRelationType());
                    edge.setEvidence(rel.getEvidence());
                    edge.setConfidence(rel.getConfidence());
                    edge.setEvidenceCount(rel.getEvidenceCount());
                    edges.add(edge);
                }

                if (!visitedEntities.contains(neighborId)) {
                    visitedEntities.add(neighborId);
                    entityLevel.put(neighborId, currentLevel + 1);

                    Entity neighbor = entityMapper.selectById(neighborId);
                    if (neighbor != null) {
                        GraphNode node = new GraphNode();
                        node.setId(neighbor.getId());
                        node.setName(neighbor.getName());
                        node.setType(neighbor.getType());
                        node.setFrequency(neighbor.getFrequency());
                        node.setLevel(currentLevel + 1);
                        node.setSymbol("circle");
                        nodes.add(node);
                    }

                    queue.add(neighborId);
                }
            }
        }

        EntityGraphDTO graph = new EntityGraphDTO();
        graph.setNodes(nodes);
        graph.setEdges(edges);
        return graph;
    }

    @Override
    public List<EntityDetailDTO> searchEntities(String keyword) {
        List<Entity> entities = entityMapper.searchByKeyword(keyword);
        List<EntityDetailDTO> results = new ArrayList<>();

        for (Entity entity : entities) {
            EntityDetailDTO dto = new EntityDetailDTO();
            dto.setId(entity.getId());
            dto.setName(entity.getName());
            dto.setType(entity.getType());
            dto.setFrequency(entity.getFrequency());
            dto.setFirstSeen(entity.getFirstSeen() != null ? entity.getFirstSeen().format(DATE_FORMATTER) : null);
            dto.setLastSeen(entity.getLastSeen() != null ? entity.getLastSeen().format(DATE_FORMATTER) : null);
            results.add(dto);
        }

        return results;
    }

    @Override
    @Transactional
    public void processRecordWithEntitiesAndRelations(Long recordId, String personsJson, String countriesJson,
                                                       String organizationsJson, String location,
                                                       String timeValue, String rawText,
                                                       List<RelationshipInfo> relationships, Long sourceRecordId) {
        try {
            Set<String> allEntities = new HashSet<>();
            Map<String, String> nameToTypeMap = new HashMap<>();

            if (personsJson != null && !personsJson.isEmpty()) {
                try {
                    List<String> persons = objectMapper.readValue(personsJson, new TypeReference<List<String>>() {});
                    for (String person : persons) {
                        if (person != null && !person.trim().isEmpty()) {
                            String name = person.trim();
                            allEntities.add(name + "|person");
                            nameToTypeMap.put(name, "person");
                        }
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse persons JSON: {}", personsJson);
                }
            }

            if (countriesJson != null && !countriesJson.isEmpty()) {
                try {
                    List<String> countries = objectMapper.readValue(countriesJson, new TypeReference<List<String>>() {});
                    for (String country : countries) {
                        if (country != null && !country.trim().isEmpty()) {
                            String name = country.trim();
                            allEntities.add(name + "|country");
                            nameToTypeMap.put(name, "country");
                        }
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse countries JSON: {}", countriesJson);
                }
            }

            if (organizationsJson != null && !organizationsJson.isEmpty()) {
                try {
                    List<String> orgs = objectMapper.readValue(organizationsJson, new TypeReference<List<String>>() {});
                    for (String org : orgs) {
                        if (org != null && !org.trim().isEmpty()) {
                            String name = org.trim();
                            allEntities.add(name + "|organization");
                            nameToTypeMap.put(name, "organization");
                        }
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse organizations JSON: {}", organizationsJson);
                }
            }

            if (location != null && !location.trim().isEmpty()) {
                for (String loc : location.split("[,;]")) {
                    if (!loc.trim().isEmpty()) {
                        String name = loc.trim();
                        allEntities.add(name + "|location");
                        nameToTypeMap.put(name, "location");
                    }
                }
            }

            if (timeValue != null && !timeValue.trim().isEmpty()) {
                for (String time : timeValue.split("[,;]")) {
                    if (!time.trim().isEmpty()) {
                        String name = time.trim();
                        allEntities.add(name + "|time");
                        nameToTypeMap.put(name, "time");
                    }
                }
            }

            Set<Long> entityIds = new HashSet<>();

            for (String entityStr : allEntities) {
                String[] parts = entityStr.split("\\|");
                String name = parts[0];
                String type = parts.length > 1 ? parts[1] : "organization";

                Long entityId = findOrCreateEntity(name, type);
                if (entityId != null) {
                    entityIds.add(entityId);
                    recordEntityRelMapper.insertRelation(recordId, entityId);
                    entityMapper.updateFrequency(entityId, recordEntityRelMapper.countRecordsByEntityId(entityId));
                }
            }

            if (relationships != null) {
                for (RelationshipInfo relInfo : relationships) {
                    if (relInfo.getFrom() == null || relInfo.getTo() == null || relInfo.getType() == null) {
                        continue;
                    }

                    String fromType = inferEntityType(relInfo.getFrom(), nameToTypeMap);
                    String toType = inferEntityType(relInfo.getTo(), nameToTypeMap);

                    Long fromEntityId = findOrCreateEntity(relInfo.getFrom(), fromType);
                    Long toEntityId = findOrCreateEntity(relInfo.getTo(), toType);

                    if (fromEntityId != null && toEntityId != null) {
                        createOrUpdateRelation(fromEntityId, toEntityId, relInfo.getType(),
                                relInfo.getEvidence(), relInfo.getConfidence(), sourceRecordId);
                    }
                }
            }

            log.info("Processed record {}: created/linked {} entities", recordId, entityIds.size());
        } catch (Exception e) {
            log.error("Failed to process record with entities: {}", e.getMessage(), e);
        }
    }

    private String inferEntityType(String entityName, Map<String, String> nameToTypeMap) {
        String type = nameToTypeMap.get(entityName);
        if (type != null) {
            return type;
        }
        List<Entity> existingEntities = entityMapper.findByName(entityName);
        for (Entity entity : existingEntities) {
            if (entity.getName().equals(entityName)) {
                return entity.getType();
            }
        }
        return "organization";
    }

    @Override
    @Transactional
    public void reprocessAllRecords() {
        log.info("Starting reprocessing of all records...");

        QueryWrapper<IntelligenceRecord> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("id");
        List<IntelligenceRecord> records = recordMapper.selectList(wrapper);

        int count = 0;
        for (IntelligenceRecord record : records) {
            List<RelationshipInfo> emptyRelationships = new ArrayList<>();
            processRecordWithEntitiesAndRelations(
                    record.getId(),
                    record.getPersons(),
                    null,
                    null,
                    record.getLocation(),
                    record.getTimeValue(),
                    record.getRawText(),
                    emptyRelationships,
                    record.getId()
            );
            count++;

            if (count % 10 == 0) {
                log.info("Reprocessed {} records...", count);
            }
        }

        log.info("Reprocessing complete. Total records processed: {}", count);
    }

    private Long findOrCreateEntity(String name, String type) {
        Entity existing = entityMapper.findByNameAndType(name, type);
        if (existing != null) {
            return existing.getId();
        }

        Entity entity = new Entity();
        entity.setName(name);
        entity.setType(type);
        entity.setFrequency(1);
        entityMapper.insert(entity);
        return entity.getId();
    }

    private void createOrUpdateRelation(Long fromId, Long toId, String type, String evidence,
                                         Double confidence, Long recordId) {
        EntityRelation existing = relationMapper.findByFromAndToAndType(fromId, toId, type);

        if (existing != null) {
            relationMapper.incrementEvidenceCount(existing.getId(),
                    confidence != null ? BigDecimal.valueOf(confidence) : BigDecimal.ONE);
        } else {
            EntityRelation relation = new EntityRelation();
            relation.setEntityIdFrom(fromId);
            relation.setEntityIdTo(toId);
            relation.setRelationType(type);
            relation.setEvidence(evidence);
            relation.setConfidence(confidence != null ? BigDecimal.valueOf(confidence) : BigDecimal.valueOf(0.5));
            relation.setEvidenceCount(1);
            relation.setRecordId(recordId);
            relationMapper.insert(relation);
        }
    }
}
