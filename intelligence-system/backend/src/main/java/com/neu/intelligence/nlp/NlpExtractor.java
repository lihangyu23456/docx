package com.neu.intelligence.nlp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neu.intelligence.service.DeepSeekService;
import com.neu.intelligence.service.EntityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class NlpExtractor {

    private static final Logger log = LoggerFactory.getLogger(NlpExtractor.class);
    private final ThreadLocal<String> lastAnalysisError = new ThreadLocal<>();

    @Autowired
    private DeepSeekService deepSeekService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<String> extractPersons(String text) {
        ExtractionResult result = extract(text);
        if (result != null && result.getEntities() != null) {
            List<String> persons = new ArrayList<>();
            if (result.getEntities().getPersons() != null) {
                persons.addAll(result.getEntities().getPersons());
            }
            log.info("Extracted entities: persons={}, countries={}", result.getEntities().getPersons(), result.getEntities().getCountries());
            return persons;
        }
        log.warn("No extraction result for entities");
        return new ArrayList<>();
    }

    public String extractTime(String text) {
        ExtractionResult result = extract(text);
        if (result != null && result.getEntities() != null && result.getEntities().getTimes() != null) {
            List<String> times = result.getEntities().getTimes();
            if (!times.isEmpty()) {
                String time = String.join("; ", times);
                log.info("Extracted time: {}", time);
                return time;
            }
        }
        log.warn("No extraction result for time");
        return null;
    }

    public String extractLocation(String text) {
        ExtractionResult result = extract(text);
        if (result != null && result.getEntities() != null && result.getEntities().getLocations() != null) {
            List<String> locations = result.getEntities().getLocations();
            if (!locations.isEmpty()) {
                String location = String.join("; ", locations);
                log.info("Extracted location: {}", location);
                return location;
            }
        }
        log.warn("No extraction result for location");
        return null;
    }

    public String extractEvent(String text) {
        ExtractionResult result = extract(text);
        if (result != null) {
            String event = result.getEvent();
            if (event == null || event.isEmpty()) {
                event = result.getEventDetail();
            }
            if (event == null || event.isEmpty()) {
                event = result.getSummary();
            }
            log.info("Extracted event: {}", event);
            return event;
        }
        log.warn("No extraction result for event");
        return null;
    }

    public ExtractionResultWithRelations extractWithRelations(String text) {
        lastAnalysisError.remove();
        if (text == null || text.isEmpty()) {
            log.warn("Empty text provided for extraction");
            return null;
        }

        if (!deepSeekService.isConfigured()) {
            log.warn("AI intelligence analysis skipped because DEEPSEEK_API_KEY is not configured");
            lastAnalysisError.set("DEEPSEEK_API_KEY 未配置");
            return null;
        }

        try {
            List<String> chunks = splitForAnalysis(text, 3500);
            if (chunks.size() > 1) {
                log.info("Long document split into {} intelligence-analysis chunks", chunks.size());
                return extractAndMergeChunks(chunks);
            }
            log.info("Calling DeepSeek API for extraction with relations...");
            String jsonResponse = deepSeekService.extractIntelligenceWithRelations(text);
            log.info("DeepSeek API returned: {}", jsonResponse);

            if (jsonResponse == null || jsonResponse.isEmpty()) {
                log.error("Empty response from DeepSeek API");
                lastAnalysisError.set("模型返回空响应");
                return null;
            }

            if (jsonResponse.contains("\"error\"")) {
                log.error("Error in DeepSeek API response: {}", jsonResponse);
                lastAnalysisError.set("模型接口返回错误：" + jsonResponse);
                return null;
            }

            ExtractionResult result = objectMapper.readValue(normalizeJson(jsonResponse), ExtractionResult.class);

            List<EntityService.RelationshipInfo> relationships = new ArrayList<>();
            if (result.getRelationships() != null) {
                for (Relationship rel : result.getRelationships()) {
                    EntityService.RelationshipInfo info = new EntityService.RelationshipInfo();
                    info.setFrom(rel.getFrom());
                    info.setTo(rel.getTo());
                    info.setType(rel.getType());
                    info.setEvidence(rel.getEvidence());
                    info.setConfidence(rel.getConfidence());
                    relationships.add(info);
                }
            }

            log.info("Extracted {} relationships", relationships.size());
            return new ExtractionResultWithRelations(result, relationships);
        } catch (Exception e) {
            log.error("Failed to extract intelligence with relations: {}", e.getMessage(), e);
            lastAnalysisError.set("模型结果解析失败：" + e.getMessage());
            return null;
        }
    }

    public String getLastAnalysisError() {
        return lastAnalysisError.get();
    }

    private ExtractionResultWithRelations extractAndMergeChunks(List<String> chunks) throws Exception {
        List<ExtractionResult> results = new ArrayList<>();
        List<EntityService.RelationshipInfo> relationships = new ArrayList<>();
        for (int index = 0; index < chunks.size(); index++) {
            log.info("Analyzing document chunk {}/{}", index + 1, chunks.size());
            String json = deepSeekService.extractIntelligenceWithRelations(chunks.get(index));
            if (json == null || json.isBlank() || json.contains("\"error\"")) {
                log.error("Intelligence analysis failed for chunk {}/{}: {}", index + 1, chunks.size(), json);
                lastAnalysisError.set("第 " + (index + 1) + "/" + chunks.size() + " 个分块分析失败：" + json);
                return null;
            }
            ExtractionResult result = objectMapper.readValue(normalizeJson(json), ExtractionResult.class);
            results.add(result);
            appendRelationships(result, relationships);
        }
        return new ExtractionResultWithRelations(mergeResults(results), relationships);
    }

    private void appendRelationships(ExtractionResult result, List<EntityService.RelationshipInfo> target) {
        if (result.getRelationships() == null) return;
        for (Relationship rel : result.getRelationships()) {
            EntityService.RelationshipInfo info = new EntityService.RelationshipInfo();
            info.setFrom(rel.getFrom());
            info.setTo(rel.getTo());
            info.setType(rel.getType());
            info.setEvidence(rel.getEvidence());
            info.setConfidence(rel.getConfidence());
            target.add(info);
        }
    }

    private ExtractionResult mergeResults(List<ExtractionResult> results) {
        ExtractionResult merged = new ExtractionResult();
        Entities entities = new Entities();
        entities.setPersons(mergeEntityValues(results, "person"));
        entities.setCountries(mergeEntityValues(results, "country"));
        entities.setOrganizations(mergeEntityValues(results, "organization"));
        entities.setLocations(mergeEntityValues(results, "location"));
        entities.setTimes(mergeEntityValues(results, "time"));
        merged.setEntities(entities);

        List<Relationship> rawRelations = new ArrayList<>();
        List<IntelligenceItemData> items = new ArrayList<>();
        List<String> summaries = new ArrayList<>();
        List<String> events = new ArrayList<>();
        for (ExtractionResult result : results) {
            if (result.getRelationships() != null) rawRelations.addAll(result.getRelationships());
            if (result.getIntelligenceItems() != null) items.addAll(result.getIntelligenceItems());
            addNonBlank(summaries, result.getSummary());
            addNonBlank(events, result.getEventDetail() == null ? result.getEvent() : result.getEventDetail());
        }
        merged.setRelationships(rawRelations);
        merged.setIntelligenceItems(items);
        merged.setSummary(String.join("；", summaries));
        merged.setEvent(items.size() == 1 ? items.get(0).getEvent()
                : items.isEmpty() ? String.join("；", summaries) : "文档包含 " + items.size() + " 条独立情报事项");
        merged.setEventDetail(String.join("；", events));
        return merged;
    }

    private List<String> mergeEntityValues(List<ExtractionResult> results, String type) {
        Set<String> values = new LinkedHashSet<>();
        for (ExtractionResult result : results) {
            Entities entities = result.getEntities();
            if (entities == null) continue;
            List<String> source = switch (type) {
                case "person" -> entities.getPersons();
                case "country" -> entities.getCountries();
                case "organization" -> entities.getOrganizations();
                case "location" -> entities.getLocations();
                default -> entities.getTimes();
            };
            if (source != null) source.stream().filter(value -> value != null && !value.isBlank()).forEach(values::add);
        }
        return new ArrayList<>(values);
    }

    private void addNonBlank(List<String> values, String value) {
        if (value != null && !value.isBlank() && !values.contains(value)) values.add(value);
    }

    private String normalizeJson(String response) {
        String value = response == null ? "" : response.trim();
        if (value.startsWith("```")) {
            int firstLineEnd = value.indexOf('\n');
            if (firstLineEnd >= 0) value = value.substring(firstLineEnd + 1);
            if (value.endsWith("```")) value = value.substring(0, value.length() - 3);
        }
        return value.trim();
    }

    private List<String> splitForAnalysis(String text, int maxLength) {
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + maxLength, text.length());
            if (end < text.length()) {
                int boundary = Math.max(text.lastIndexOf('\n', end), text.lastIndexOf('。', end));
                if (boundary > start + maxLength / 2) end = boundary + 1;
            }
            chunks.add(text.substring(start, end));
            start = end;
        }
        return chunks;
    }

    private ExtractionResult extract(String text) {
        if (text == null || text.isEmpty()) {
            log.warn("Empty text provided for extraction");
            return null;
        }

        try {
            log.info("Calling DeepSeek API for extraction...");
            String jsonResponse = deepSeekService.extractIntelligence(text);
            log.info("DeepSeek API returned: {}", jsonResponse);

            if (jsonResponse == null || jsonResponse.isEmpty()) {
                log.error("Empty response from DeepSeek API");
                return null;
            }

            if (jsonResponse.contains("\"error\"")) {
                log.error("Error in DeepSeek API response: {}", jsonResponse);
                return null;
            }

            ExtractionResult result = objectMapper.readValue(normalizeJson(jsonResponse), ExtractionResult.class);
            log.info("Successfully parsed extraction result: entities={}, event={}, summary={}",
                    result.getEntities(), result.getEvent(), result.getSummary());
            return result;
        } catch (Exception e) {
            log.error("Failed to extract intelligence: {}", e.getMessage(), e);
            return null;
        }
    }

    public static class ExtractionResultWithRelations {
        private ExtractionResult result;
        private List<EntityService.RelationshipInfo> relationships;

        public ExtractionResultWithRelations(ExtractionResult result, List<EntityService.RelationshipInfo> relationships) {
            this.result = result;
            this.relationships = relationships;
        }

        public ExtractionResult getResult() { return result; }
        public List<EntityService.RelationshipInfo> getRelationships() { return relationships; }
    }

    public static class ExtractionResult {
        private Entities entities;
        private List<Relationship> relationships;
        private String event;
        private String eventDetail;
        private String summary;
        private List<IntelligenceItemData> intelligenceItems;

        public Entities getEntities() { return entities; }
        public void setEntities(Entities entities) { this.entities = entities; }

        public List<Relationship> getRelationships() { return relationships; }
        public void setRelationships(List<Relationship> relationships) { this.relationships = relationships; }

        public String getEvent() { return event; }
        public void setEvent(String event) { this.event = event; }

        public String getEventDetail() { return eventDetail; }
        public void setEventDetail(String eventDetail) { this.eventDetail = eventDetail; }

        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }

        public List<IntelligenceItemData> getIntelligenceItems() { return intelligenceItems; }
        public void setIntelligenceItems(List<IntelligenceItemData> intelligenceItems) { this.intelligenceItems = intelligenceItems; }
    }

    public static class IntelligenceItemData {
        private List<String> persons;
        private List<String> countries;
        private List<String> organizations;
        private String timeValue;
        private String location;
        private String event;
        private String eventDetail;
        private String summary;
        private String evidence;

        public List<String> getPersons() { return persons; }
        public void setPersons(List<String> persons) { this.persons = persons; }
        public List<String> getCountries() { return countries; }
        public void setCountries(List<String> countries) { this.countries = countries; }
        public List<String> getOrganizations() { return organizations; }
        public void setOrganizations(List<String> organizations) { this.organizations = organizations; }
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
    }

    public static class Relationship {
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

    public static class Entities {
        private List<String> persons;
        private List<String> countries;
        private List<String> organizations;
        private List<String> locations;
        private List<String> times;

        public List<String> getPersons() { return persons; }
        public void setPersons(List<String> persons) { this.persons = persons; }

        public List<String> getCountries() { return countries; }
        public void setCountries(List<String> countries) { this.countries = countries; }

        public List<String> getOrganizations() { return organizations; }
        public void setOrganizations(List<String> organizations) { this.organizations = organizations; }

        public List<String> getLocations() { return locations; }
        public void setLocations(List<String> locations) { this.locations = locations; }

        public List<String> getTimes() { return times; }
        public void setTimes(List<String> times) { this.times = times; }
    }
}
