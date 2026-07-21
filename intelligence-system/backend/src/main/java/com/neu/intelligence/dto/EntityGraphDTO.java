package com.neu.intelligence.dto;

import java.math.BigDecimal;
import java.util.List;

public class EntityGraphDTO {
    private List<GraphNode> nodes;
    private List<GraphEdge> edges;

    public List<GraphNode> getNodes() { return nodes; }
    public void setNodes(List<GraphNode> nodes) { this.nodes = nodes; }

    public List<GraphEdge> getEdges() { return edges; }
    public void setEdges(List<GraphEdge> edges) { this.edges = edges; }

    public static class GraphNode {
        private Long id;
        private String name;
        private String type;
        private Integer frequency;
        private Integer level;
        private String symbol;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public Integer getFrequency() { return frequency; }
        public void setFrequency(Integer frequency) { this.frequency = frequency; }

        public Integer getLevel() { return level; }
        public void setLevel(Integer level) { this.level = level; }

        public String getSymbol() { return symbol; }
        public void setSymbol(String symbol) { this.symbol = symbol; }
    }

    public static class GraphEdge {
        private Long id;
        private Long source;
        private Long target;
        private String relationType;
        private String evidence;
        private BigDecimal confidence;
        private Integer evidenceCount;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public Long getSource() { return source; }
        public void setSource(Long source) { this.source = source; }

        public Long getTarget() { return target; }
        public void setTarget(Long target) { this.target = target; }

        public String getRelationType() { return relationType; }
        public void setRelationType(String relationType) { this.relationType = relationType; }

        public String getEvidence() { return evidence; }
        public void setEvidence(String evidence) { this.evidence = evidence; }

        public BigDecimal getConfidence() { return confidence; }
        public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }

        public Integer getEvidenceCount() { return evidenceCount; }
        public void setEvidenceCount(Integer evidenceCount) { this.evidenceCount = evidenceCount; }
    }
}
