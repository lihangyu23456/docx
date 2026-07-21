package com.neu.intelligence.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ParsedDocument {
    private final List<TextBlock> textBlocks = new ArrayList<>();
    private final List<ParsedTable> tables = new ArrayList<>();
    private final List<ParsedImage> images = new ArrayList<>();
    private final Map<String, String> metadata = new LinkedHashMap<>();

    public List<TextBlock> getTextBlocks() { return textBlocks; }
    public List<ParsedTable> getTables() { return tables; }
    public List<ParsedImage> getImages() { return images; }
    public Map<String, String> getMetadata() { return metadata; }

    public String getFullText() {
        StringBuilder result = new StringBuilder();
        for (TextBlock block : textBlocks) {
            if (block.text() != null && !block.text().isBlank()) result.append(block.text()).append('\n');
        }
        for (ParsedTable table : tables) {
            result.append("[表格] ").append(table.asText()).append('\n');
        }
        return result.toString();
    }

    public record TextBlock(String text, String sourceLocator) {}
    public record ParsedTable(List<List<String>> rows, String context, String sourceLocator) {
        public String asText() {
            StringBuilder value = new StringBuilder();
            for (List<String> row : rows) value.append(String.join(" | ", row)).append('\n');
            return value.toString();
        }
    }
    public record ParsedImage(byte[] data, String contentType, String context, String sourceLocator) {}
}
