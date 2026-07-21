package com.neu.intelligence.dto;

public class RelatedEntityDTO {
    private String entityName;
    private String entityType;
    private String relationType;

    public RelatedEntityDTO() {}

    public RelatedEntityDTO(String entityName, String entityType, String relationType) {
        this.entityName = entityName;
        this.entityType = entityType;
        this.relationType = relationType;
    }

    public String getEntityName() { return entityName; }
    public void setEntityName(String entityName) { this.entityName = entityName; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public String getRelationType() { return relationType; }
    public void setRelationType(String relationType) { this.relationType = relationType; }
}
