package com.neu.intelligence.dto;

import java.math.BigDecimal;
import java.util.List;

public class EntityDetailDTO {
    private Long id;
    private String name;
    private String type;
    private Integer frequency;
    private String firstSeen;
    private String lastSeen;
    private List<RelatedEntityDTO> level1Entities;
    private List<RecordSummaryDTO> relatedRecords;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Integer getFrequency() { return frequency; }
    public void setFrequency(Integer frequency) { this.frequency = frequency; }

    public String getFirstSeen() { return firstSeen; }
    public void setFirstSeen(String firstSeen) { this.firstSeen = firstSeen; }

    public String getLastSeen() { return lastSeen; }
    public void setLastSeen(String lastSeen) { this.lastSeen = lastSeen; }

    public List<RelatedEntityDTO> getLevel1Entities() { return level1Entities; }
    public void setLevel1Entities(List<RelatedEntityDTO> level1Entities) { this.level1Entities = level1Entities; }

    public List<RecordSummaryDTO> getRelatedRecords() { return relatedRecords; }
    public void setRelatedRecords(List<RecordSummaryDTO> relatedRecords) { this.relatedRecords = relatedRecords; }

    public static class RelatedEntityDTO {
        private Long id;
        private String name;
        private String type;
        private String relationType;
        private String evidence;
        private BigDecimal confidence;
        private Integer evidenceCount;
        private Integer recordCount;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getRelationType() { return relationType; }
        public void setRelationType(String relationType) { this.relationType = relationType; }

        public String getEvidence() { return evidence; }
        public void setEvidence(String evidence) { this.evidence = evidence; }

        public BigDecimal getConfidence() { return confidence; }
        public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }

        public Integer getEvidenceCount() { return evidenceCount; }
        public void setEvidenceCount(Integer evidenceCount) { this.evidenceCount = evidenceCount; }

        public Integer getRecordCount() { return recordCount; }
        public void setRecordCount(Integer recordCount) { this.recordCount = recordCount; }
    }

    public static class RecordSummaryDTO {
        private Long id;
        private String sourceFile;
        private String event;
        private Integer attachmentCount;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getSourceFile() { return sourceFile; }
        public void setSourceFile(String sourceFile) { this.sourceFile = sourceFile; }

        public String getEvent() { return event; }
        public void setEvent(String event) { this.event = event; }

        public Integer getAttachmentCount() { return attachmentCount; }
        public void setAttachmentCount(Integer attachmentCount) { this.attachmentCount = attachmentCount; }
    }
}
