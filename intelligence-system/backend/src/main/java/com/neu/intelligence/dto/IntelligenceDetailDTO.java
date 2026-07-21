package com.neu.intelligence.dto;

import java.util.List;

public class IntelligenceDetailDTO {
    private Long id;
    private String sourceFile;
    private List<String> persons;
    private String timeValue;
    private String location;
    private String event;
    private String eventDetail;
    private String summary;
    private String rawText;
    private List<AttachmentDTO> attachments;
    private List<IntelligenceItemDTO> items;
    private String documentType;
    private String parseStatus;
    private String parseError;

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

    public String getEventDetail() { return eventDetail; }
    public void setEventDetail(String eventDetail) { this.eventDetail = eventDetail; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getRawText() { return rawText; }
    public void setRawText(String rawText) { this.rawText = rawText; }

    public List<AttachmentDTO> getAttachments() { return attachments; }
    public void setAttachments(List<AttachmentDTO> attachments) { this.attachments = attachments; }

    public List<IntelligenceItemDTO> getItems() { return items; }
    public void setItems(List<IntelligenceItemDTO> items) { this.items = items; }
    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }
    public String getParseStatus() { return parseStatus; }
    public void setParseStatus(String parseStatus) { this.parseStatus = parseStatus; }
    public String getParseError() { return parseError; }
    public void setParseError(String parseError) { this.parseError = parseError; }
}
