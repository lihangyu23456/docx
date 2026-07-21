package com.neu.intelligence.dto;

public class FusionRequestDTO {
    private String entityType;
    private String entityValue;
    private java.util.List<Long> recordIds;

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public String getEntityValue() { return entityValue; }
    public void setEntityValue(String entityValue) { this.entityValue = entityValue; }

    public java.util.List<Long> getRecordIds() { return recordIds; }
    public void setRecordIds(java.util.List<Long> recordIds) { this.recordIds = recordIds; }
}
