package com.neu.intelligence.dto;

import java.util.List;
import java.util.Map;

public class AdminDataDTO {
    private String resource;
    private long total;
    private List<Map<String, Object>> rows;

    public String getResource() { return resource; }
    public void setResource(String resource) { this.resource = resource; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public List<Map<String, Object>> getRows() { return rows; }
    public void setRows(List<Map<String, Object>> rows) { this.rows = rows; }
}
