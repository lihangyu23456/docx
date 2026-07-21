package com.neu.intelligence.service.impl;

import com.neu.intelligence.dto.GraphDataDTO;
import com.neu.intelligence.dto.GraphEdgeDTO;
import com.neu.intelligence.entity.Entity;
import com.neu.intelligence.entity.EntityRelation;
import com.neu.intelligence.entity.IntelligenceRecord;
import com.neu.intelligence.mapper.EntityMapper;
import com.neu.intelligence.mapper.EntityRelationMapper;
import com.neu.intelligence.mapper.IntelligenceItemMapper;
import com.neu.intelligence.mapper.IntelligenceRecordMapper;
import com.neu.intelligence.mapper.RecordEntityRelMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GraphServiceImplTest {
    @Test
    void entityRelationEdgeContainsStoredRelationshipDetails() {
        IntelligenceRecordMapper recordMapper = mock(IntelligenceRecordMapper.class);
        EntityMapper entityMapper = mock(EntityMapper.class);
        EntityRelationMapper relationMapper = mock(EntityRelationMapper.class);
        RecordEntityRelMapper recordEntityRelMapper = mock(RecordEntityRelMapper.class);
        IntelligenceItemMapper itemMapper = mock(IntelligenceItemMapper.class);

        Entity person = entity(1L, "林海峰", "person");
        Entity organization = entity(2L, "华东监测中心", "organization");
        EntityRelation relation = new EntityRelation();
        relation.setEntityIdFrom(1L);
        relation.setEntityIdTo(2L);
        relation.setRelationType("belongs_to");
        relation.setConfidence(new BigDecimal("0.91"));
        relation.setEvidence("林海峰代表华东监测中心");
        relation.setEvidenceCount(3);
        relation.setRecordId(27L);

        when(entityMapper.selectList(null)).thenReturn(List.of(person, organization));
        when(relationMapper.findTopRelations()).thenReturn(List.of(relation));
        when(recordMapper.selectList(null)).thenReturn(List.of());

        GraphServiceImpl service = new GraphServiceImpl(
                recordMapper, entityMapper, relationMapper, recordEntityRelMapper, itemMapper);
        GraphDataDTO graph = service.getGraphData();

        assertThat(graph.getEdges()).hasSize(1);
        GraphEdgeDTO edge = graph.getEdges().get(0);
        assertThat(edge.getSourceName()).isEqualTo("林海峰");
        assertThat(edge.getTargetName()).isEqualTo("华东监测中心");
        assertThat(edge.getRelationType()).isEqualTo("belongs_to");
        assertThat(edge.getLabel()).isEqualTo("归属");
        assertThat(edge.getConfidence()).isEqualByComparingTo("0.91");
        assertThat(edge.getEvidence()).isEqualTo("林海峰代表华东监测中心");
        assertThat(edge.getEvidenceCount()).isEqualTo(3);
        assertThat(edge.getRecordId()).isEqualTo(27L);
    }

    @Test
    void entityRecordEdgeHasNamesWithoutInventedRelationshipDetails() {
        IntelligenceRecordMapper recordMapper = mock(IntelligenceRecordMapper.class);
        EntityMapper entityMapper = mock(EntityMapper.class);
        EntityRelationMapper relationMapper = mock(EntityRelationMapper.class);
        RecordEntityRelMapper recordEntityRelMapper = mock(RecordEntityRelMapper.class);
        IntelligenceItemMapper itemMapper = mock(IntelligenceItemMapper.class);

        Entity person = entity(1L, "林海峰", "person");
        IntelligenceRecord record = new IntelligenceRecord();
        record.setId(29L);
        record.setSourceFile("acceptance.docx");
        record.setSummary("供应链风险监测平台发布");
        record.setEvent("平台发布");

        when(entityMapper.selectList(null)).thenReturn(List.of(person));
        when(relationMapper.findTopRelations()).thenReturn(List.of());
        when(recordMapper.selectList(null)).thenReturn(List.of(record));
        when(itemMapper.findRecordEntityLinks()).thenReturn(List.of(Map.of(
                "record_id", 29L,
                "entity_name", "林海峰",
                "entity_type", "person")));

        GraphServiceImpl service = new GraphServiceImpl(
                recordMapper, entityMapper, relationMapper, recordEntityRelMapper, itemMapper);
        GraphEdgeDTO edge = service.getGraphData().getEdges().get(0);

        assertThat(edge.getSourceName()).isEqualTo("林海峰");
        assertThat(edge.getTargetName()).isEqualTo("供应链风险监测平台发布");
        assertThat(edge.getLabel()).isEqualTo("涉及");
        assertThat(edge.getRelationType()).isNull();
        assertThat(edge.getConfidence()).isNull();
        assertThat(edge.getEvidence()).isNull();
        assertThat(edge.getEvidenceCount()).isNull();
        assertThat(edge.getRecordId()).isNull();
    }

    private Entity entity(Long id, String name, String type) {
        Entity entity = new Entity();
        entity.setId(id);
        entity.setName(name);
        entity.setType(type);
        entity.setFrequency(1);
        return entity;
    }
}
