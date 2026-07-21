package com.neu.intelligence.parser;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class DocumentParserRegistry {
    private final List<DocumentParser> parsers;

    public DocumentParserRegistry(List<DocumentParser> parsers) { this.parsers = parsers; }

    public DocumentParser resolve(String filename) {
        String extension = extensionOf(filename);
        return parsers.stream().filter(parser -> parser.supports(extension)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("不支持的文档格式，仅支持 DOCX、TXT 和 PDF"));
    }

    private String extensionOf(String filename) {
        if (filename == null) return "";
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
