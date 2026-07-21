package com.neu.intelligence.dto;

import java.util.List;

public class GraphDataDTO {
    private List<GraphNodeDTO> nodes;
    private List<GraphEdgeDTO> edges;

    public List<GraphNodeDTO> getNodes() { return nodes; }
    public void setNodes(List<GraphNodeDTO> nodes) { this.nodes = nodes; }

    public List<GraphEdgeDTO> getEdges() { return edges; }
    public void setEdges(List<GraphEdgeDTO> edges) { this.edges = edges; }
}
