package com.neu.intelligence.parser;

import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
public class DocxDocumentParser implements DocumentParser {
    @Override public boolean supports(String extension) { return "docx".equals(extension); }

    @Override
    public ParsedDocument parse(MultipartFile file) throws Exception {
        ParsedDocument result = new ParsedDocument();
        try (InputStream input = file.getInputStream(); XWPFDocument document = new XWPFDocument(input)) {
            int paragraphNumber = 0;
            int tableNumber = 0;
            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    paragraphNumber++;
                    String text = paragraph.getText();
                    String locator = "段落 " + paragraphNumber;
                    if (text != null && !text.isBlank()) result.getTextBlocks().add(new ParsedDocument.TextBlock(text, locator));
                    for (XWPFRun run : paragraph.getRuns()) {
                        for (XWPFPicture picture : run.getEmbeddedPictures()) {
                            XWPFPictureData data = picture.getPictureData();
                            result.getImages().add(new ParsedDocument.ParsedImage(
                                    data.getData(), data.getPackagePart().getContentType(), text, locator));
                        }
                    }
                } else if (element instanceof XWPFTable table) {
                    tableNumber++;
                    List<List<String>> rows = new ArrayList<>();
                    for (XWPFTableRow row : table.getRows()) {
                        rows.add(row.getTableCells().stream().map(XWPFTableCell::getText).toList());
                    }
                    result.getTables().add(new ParsedDocument.ParsedTable(rows, table.getText(), "表格 " + tableNumber));
                }
            }
        }
        if (result.getFullText().isBlank()) throw new IllegalArgumentException("DOCX 文档没有可解析文本");
        return result;
    }

    @Override public String documentType() { return "DOCX"; }
    @Override public String parserVersion() { return "docx-1.0"; }
}
