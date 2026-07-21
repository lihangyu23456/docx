package com.neu.intelligence.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("entity_relations")
public class EntityRelation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long entityIdFrom;

    private Long entityIdTo;

    private String relationType;

    private String evidence;

    private BigDecimal confidence;

    private Integer evidenceCount;

    private Long recordId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEntityIdFrom() { return entityIdFrom; }
    public void setEntityIdFrom(Long entityIdFrom) { this.entityIdFrom = entityIdFrom; }

    public Long getEntityIdTo() { return entityIdTo; }
    public void setEntityIdTo(Long entityIdTo) { this.entityIdTo = entityIdTo; }

    public String getRelationType() { return relationType; }
    public void setRelationType(String relationType) { this.relationType = relationType; }

    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }

    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }

    public Integer getEvidenceCount() { return evidenceCount; }
    public void setEvidenceCount(Integer evidenceCount) { this.evidenceCount = evidenceCount; }

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
