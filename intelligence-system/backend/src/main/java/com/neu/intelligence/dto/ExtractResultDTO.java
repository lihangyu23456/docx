package com.neu.intelligence.dto;

import java.util.List;

public class ExtractResultDTO {
    private Long recordId;
    private String sourceFile;
    private List<String> persons;
    private String timeValue;
    private String location;
    private String event;
    private String eventDetail;
    private String summary;
    private String rawText;
    private Integer attachmentCount;
    private List<IntelligenceItemDTO> items;
    private String documentType;
    private String mimeType;
    private String parseStatus;
    private String parseError;

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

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

    public Integer getAttachmentCount() { return attachmentCount; }
    public void setAttachmentCount(Integer attachmentCount) { this.attachmentCount = attachmentCount; }

    public List<IntelligenceItemDTO> getItems() { return items; }
    public void setItems(List<IntelligenceItemDTO> items) { this.items = items; }
    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public String getParseStatus() { return parseStatus; }
    public void setParseStatus(String parseStatus) { this.parseStatus = parseStatus; }
    public String getParseError() { return parseError; }
    public void setParseError(String parseError) { this.parseError = parseError; }
}
