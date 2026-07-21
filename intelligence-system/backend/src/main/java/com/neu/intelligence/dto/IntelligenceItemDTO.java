package com.neu.intelligence.dto;

import java.util.List;

public class IntelligenceItemDTO {
    private Long id;
    private Long recordId;
    private Integer itemOrder;
    private String sourceFile;
    private List<String> persons;
    private String timeValue;
    private String location;
    private String event;
    private String eventDetail;
    private String summary;
    private String evidence;
    private String matchedField;
    private String sourceLocator;
    private String documentType;
    private String parseStatus;
    private List<RelatedEntityDTO> relatedEntities;
    private List<AttachmentDTO> attachments;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }
    public Integer getItemOrder() { return itemOrder; }
    public void setItemOrder(Integer itemOrder) { this.itemOrder = itemOrder; }
    public String getSourceFile() { return sourceFile; }
    public void setSourceFile(String sourceFile) { this.sourceFile = sourceFile; }
    public List<String> getPersons() { return persons; }
    public void setPersons(List<String> persons) { this.persons = persons; }
    public String getTimeValue() { return timeValue; }
    public void setTimeValue(String timeValue) { this.timeValue = timeValue; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getEvent() { return event; }
    public void setEvent(String event) { this.event = event; }
    public String getEventDetail() { return eventDetail; }
    public void setEventDetail(String eventDetail) { this.eventDetail = eventDetail; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }
    public String getMatchedField() { return matchedField; }
    public void setMatchedField(String matchedField) { this.matchedField = matchedField; }
    public String getSourceLocator() { return sourceLocator; }
    public void setSourceLocator(String sourceLocator) { this.sourceLocator = sourceLocator; }
    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }
    public String getParseStatus() { return parseStatus; }
    public void setParseStatus(String parseStatus) { this.parseStatus = parseStatus; }
    public List<RelatedEntityDTO> getRelatedEntities() { return relatedEntities; }
    public void setRelatedEntities(List<RelatedEntityDTO> relatedEntities) { this.relatedEntities = relatedEntities; }
    public List<AttachmentDTO> getAttachments() { return attachments; }
    public void setAttachments(List<AttachmentDTO> attachments) { this.attachments = attachments; }
}
