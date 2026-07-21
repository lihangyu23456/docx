package com.neu.intelligence.service.impl;

import com.neu.intelligence.dto.GraphDataDTO;
import com.neu.intelligence.dto.GraphEdgeDTO;
import com.neu.intelligence.dto.GraphNodeDTO;
import com.neu.intelligence.entity.Entity;
import com.neu.intelligence.entity.EntityRelation;
import com.neu.intelligence.entity.IntelligenceRecord;
import com.neu.intelligence.mapper.EntityMapper;
import com.neu.intelligence.mapper.EntityRelationMapper;
import com.neu.intelligence.mapper.IntelligenceRecordMapper;
import com.neu.intelligence.mapper.IntelligenceItemMapper;
import com.neu.intelligence.mapper.RecordEntityRelMapper;
import com.neu.intelligence.service.GraphService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class GraphServiceImpl implements GraphService {
    private final IntelligenceRecordMapper recordMapper;
    private final EntityMapper entityMapper;
    private final EntityRelationMapper relationMapper;
    private final RecordEntityRelMapper recordEntityRelMapper;
    private final IntelligenceItemMapper itemMapper;

    public GraphServiceImpl(IntelligenceRecordMapper recordMapper,
                            EntityMapper entityMapper,
                            EntityRelationMapper relationMapper,
                            RecordEntityRelMapper recordEntityRelMapper,
                            IntelligenceItemMapper itemMapper) {
        this.recordMapper = recordMapper;
        this.entityMapper = entityMapper;
        this.relationMapper = relationMapper;
        this.recordEntityRelMapper = recordEntityRelMapper;
        this.itemMapper = itemMapper;
    }

    @Override
    public GraphDataDTO getGraphData() {
        List<GraphNodeDTO> nodes = new ArrayList<>();
        List<GraphEdgeDTO> edges = new ArrayList<>();
        Set<String> nodeIds = new HashSet<>();
        Set<String> edgeIds = new HashSet<>();

        List<Entity> entities = entityMapper.selectList(null);
        Map<Long, Entity> entitiesById = new HashMap<>();
        for (Entity entity : entities) {
            entitiesById.put(entity.getId(), entity);
            addEntityNode(entity, nodes, nodeIds);
        }

        for (EntityRelation relation : relationMapper.findTopRelations()) {
            Entity source = entitiesById.get(relation.getEntityIdFrom());
            Entity target = entitiesById.get(relation.getEntityIdTo());
            if (source == null || target == null) continue;
            addEntityRelationEdge(source, target, relation, edges, edgeIds);
        }

        List<IntelligenceRecord> records = recordMapper.selectList(null);
        List<Long> recordIds = new ArrayList<>();
        Map<String, String> canonicalRecordNodes = new HashMap<>();
        Map<Long, String> recordNodeByRecordId = new HashMap<>();
        Map<Long, String> recordNameByRecordId = new HashMap<>();
        for (IntelligenceRecord record : records) {
            recordIds.add(record.getId());
            String recordKey = safe(record.getSourceFile()) + "|" + safe(record.getEvent());
            String nodeId = canonicalRecordNodes.get(recordKey);
            if (nodeId == null) {
                nodeId = "record_" + record.getId();
                canonicalRecordNodes.put(recordKey, nodeId);
                addRecordNode(record, nodes, nodeIds);
            }
            recordNodeByRecordId.put(record.getId(), nodeId);
            recordNameByRecordId.put(record.getId(), recordNodeName(record));
        }

        if (!recordIds.isEmpty()) {
            for (Map<String, Object> row : itemMapper.findRecordEntityLinks()) {
                Long recordId = ((Number) row.get("record_id")).longValue();
                String name = (String) row.get("entity_name");
                String type = (String) row.get("entity_type");
                Entity entity = findEntity(entities, name, type);
                if (entity != null) {
                    addEdge("entity_" + entity.getId(), recordNodeByRecordId.get(recordId),
                            entity.getName(), recordNameByRecordId.get(recordId),
                            recordRelationLabel(type), edges, edgeIds);
                }
            }
        }

        return graph(nodes, edges);
    }

    @Override
    public GraphDataDTO getGraphDataByRecordId(Long recordId) {
        IntelligenceRecord record = recordMapper.selectById(recordId);
        if (record == null) return graph(new ArrayList<>(), new ArrayList<>());

        List<GraphNodeDTO> nodes = new ArrayList<>();
        List<GraphEdgeDTO> edges = new ArrayList<>();
        Set<String> nodeIds = new HashSet<>();
        Set<String> edgeIds = new HashSet<>();
        addRecordNode(record, nodes, nodeIds);

        List<Long> entityIds = recordEntityRelMapper.findEntityIdsByRecordId(recordId);
        if (!entityIds.isEmpty()) {
            for (Entity entity : entityMapper.selectBatchIds(entityIds)) {
                addEntityNode(entity, nodes, nodeIds);
                addEdge("entity_" + entity.getId(), "record_" + recordId,
                        entity.getName(), recordNodeName(record),
                        recordRelationLabel(entity.getType()), edges, edgeIds);
            }
        }
        return graph(nodes, edges);
    }

    private void addEntityNode(Entity entity, List<GraphNodeDTO> nodes, Set<String> nodeIds) {
        String id = "entity_" + entity.getId();
        if (!nodeIds.add(id)) return;
        GraphNodeDTO node = new GraphNodeDTO();
        node.setId(id);
        node.setName(entity.getName());
        node.setCategory(entity.getType());
        node.setValue(String.valueOf(entity.getFrequency() == null ? 0 : entity.getFrequency()));
        nodes.add(node);
    }

    private void addRecordNode(IntelligenceRecord record, List<GraphNodeDTO> nodes, Set<String> nodeIds) {
        String id = "record_" + record.getId();
        if (!nodeIds.add(id)) return;
        GraphNodeDTO node = new GraphNodeDTO();
        node.setId(id);
        node.setName(record.getSummary() == null || record.getSummary().isBlank()
                ? record.getSourceFile() : record.getSummary());
        node.setCategory("record");
        node.setValue(record.getEvent() == null ? record.getSourceFile() : record.getEvent());
        nodes.add(node);
    }

    private Entity findEntity(List<Entity> entities, String name, String type) {
        for (Entity entity : entities) {
            if (entity.getName().equals(name) && entity.getType().equals(type)) return entity;
        }
        return null;
    }

    private void addEdge(String source, String target, String sourceName, String targetName, String label,
                         List<GraphEdgeDTO> edges, Set<String> edgeIds) {
        String id = source + "|" + target + "|" + label;
        if (!edgeIds.add(id)) return;
        GraphEdgeDTO edge = new GraphEdgeDTO();
        edge.setSource(source);
        edge.setTarget(target);
        edge.setSourceName(sourceName);
        edge.setTargetName(targetName);
        edge.setLabel(label);
        edges.add(edge);
    }

    private String recordNodeName(IntelligenceRecord record) {
        if (record == null) return null;
        return record.getSummary() == null || record.getSummary().isBlank()
                ? record.getSourceFile() : record.getSummary();
    }

    private void addEntityRelationEdge(Entity source, Entity target, EntityRelation relation,
                                       List<GraphEdgeDTO> edges, Set<String> edgeIds) {
        String sourceId = "entity_" + source.getId();
        String targetId = "entity_" + target.getId();
        String label = relationLabel(relation.getRelationType());
        String id = sourceId + "|" + targetId + "|" + label;
        if (!edgeIds.add(id)) return;

        GraphEdgeDTO edge = new GraphEdgeDTO();
        edge.setSource(sourceId);
        edge.setTarget(targetId);
        edge.setSourceName(source.getName());
        edge.setTargetName(target.getName());
        edge.setLabel(label);
        edge.setRelationType(relation.getRelationType());
        edge.setConfidence(relation.getConfidence());
        edge.setEvidence(relation.getEvidence());
        edge.setEvidenceCount(relation.getEvidenceCount());
        edge.setRecordId(relation.getRecordId());
        edges.add(edge);
    }

    private String recordRelationLabel(String type) {
        if ("location".equals(type)) return "发生地";
        if ("time".equals(type)) return "发生时间";
        return "涉及";
    }

    private String relationLabel(String type) {
        if (type == null) return "关联";
        return switch (type) {
            case "opposes" -> "对立";
            case "allies_with" -> "合作";
            case "targets" -> "针对";
            case "located_in" -> "位于";
            case "part_of" -> "隶属";
            case "belongs_to" -> "归属";
            case "causes" -> "导致";
            case "responds_to" -> "回应";
            case "reports_to" -> "汇报";
            case "mentions" -> "提及";
            default -> "关联";
        };
    }

    private GraphDataDTO graph(List<GraphNodeDTO> nodes, List<GraphEdgeDTO> edges) {
        GraphDataDTO result = new GraphDataDTO();
        result.setNodes(nodes);
        result.setEdges(edges);
        return result;
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
