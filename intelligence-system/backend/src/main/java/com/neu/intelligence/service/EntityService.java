package com.neu.intelligence.service;

import com.neu.intelligence.dto.EntityDetailDTO;
import com.neu.intelligence.dto.EntityGraphDTO;

import java.util.List;

public interface EntityService {

    EntityDetailDTO getEntityDetail(Long entityId);

    EntityGraphDTO getEntityGraph(Long entityId, int depth, String relationType);

    List<EntityDetailDTO> searchEntities(String keyword);

    void processRecordWithEntitiesAndRelations(Long recordId, String personsJson, String countriesJson,
                                               String organizationsJson, String location, String timeValue,
                                               String rawText, List<RelationshipInfo> relationships, Long sourceRecordId);

    void reprocessAllRecords();

    public static class RelationshipInfo {
        private String from;
        private String to;
        private String type;
        private String evidence;
        private Double confidence;

        public String getFrom() { return from; }
        public void setFrom(String from) { this.from = from; }

        public String getTo() { return to; }
        public void setTo(String to) { this.to = to; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getEvidence() { return evidence; }
        public void setEvidence(String evidence) { this.evidence = evidence; }

        public Double getConfidence() { return confidence; }
        public void setConfidence(Double confidence) { this.confidence = confidence; }
    }
}
