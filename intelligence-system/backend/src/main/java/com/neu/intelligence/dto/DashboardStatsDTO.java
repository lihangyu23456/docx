package com.neu.intelligence.dto;

public class DashboardStatsDTO {
    private int totalRecords;
    private int totalEntities;
    private int totalRelations;
    private int totalAttachments;

    public int getTotalRecords() { return totalRecords; }
    public void setTotalRecords(int totalRecords) { this.totalRecords = totalRecords; }

    public int getTotalEntities() { return totalEntities; }
    public void setTotalEntities(int totalEntities) { this.totalEntities = totalEntities; }

    public int getTotalRelations() { return totalRelations; }
    public void setTotalRelations(int totalRelations) { this.totalRelations = totalRelations; }

    public int getTotalAttachments() { return totalAttachments; }
    public void setTotalAttachments(int totalAttachments) { this.totalAttachments = totalAttachments; }
}
