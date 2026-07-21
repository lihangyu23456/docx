package com.neu.intelligence.dto;

import java.time.LocalDateTime;
import java.util.List;

public class SearchResultDTO {
    private Long id;
    private String sourceFile;
    private List<String> persons;
    private String timeValue;
    private String location;
    private String event;
    private String highlightText;
    private Integer attachmentCount;
    private LocalDateTime createdAt;
    private List<RelatedEntityDTO> relatedEntities;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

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

    public String getHighlightText() { return highlightText; }
    public void setHighlightText(String highlightText) { this.highlightText = highlightText; }

    public Integer getAttachmentCount() { return attachmentCount; }
    public void setAttachmentCount(Integer attachmentCount) { this.attachmentCount = attachmentCount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<RelatedEntityDTO> getRelatedEntities() { return relatedEntities; }
    public void setRelatedEntities(List<RelatedEntityDTO> relatedEntities) { this.relatedEntities = relatedEntities; }
}
