package com.neu.intelligence.dto;

import java.util.List;

public class GraphNodeDTO {
    private String id;
    private String name;
    private String category;
    private String value;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
}
