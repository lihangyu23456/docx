package com.neu.intelligence.parser;

import org.springframework.web.multipart.MultipartFile;

public interface DocumentParser {
    boolean supports(String extension);
    ParsedDocument parse(MultipartFile file) throws Exception;
    String documentType();
    String parserVersion();
}
