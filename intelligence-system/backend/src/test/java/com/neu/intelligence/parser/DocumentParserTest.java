package com.neu.intelligence.parser;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentParserTest {
    @Test
    void parsesUtf8BomTxtAndKeepsParagraphLocator() throws Exception {
        byte[] content = "上海发生重要事件。\n第二段内容。".getBytes(StandardCharsets.UTF_8);
        byte[] bomContent = new byte[content.length + 3];
        bomContent[0] = (byte) 0xef;
        bomContent[1] = (byte) 0xbb;
        bomContent[2] = (byte) 0xbf;
        System.arraycopy(content, 0, bomContent, 3, content.length);

        ParsedDocument parsed = new TxtDocumentParser().parse(file("report.txt", "text/plain", bomContent));

        assertThat(parsed.getMetadata()).containsEntry("encoding", "UTF-8 BOM");
        assertThat(parsed.getTextBlocks()).hasSize(2);
        assertThat(parsed.getTextBlocks().get(1).sourceLocator()).isEqualTo("段落 2");
    }

    @Test
    void fallsBackToGb18030ForLegacyTxt() throws Exception {
        byte[] content = "北京发布情报。".getBytes(Charset.forName("GB18030"));
        ParsedDocument parsed = new TxtDocumentParser().parse(file("legacy.txt", "text/plain", content));
        assertThat(parsed.getFullText()).contains("北京发布情报");
        assertThat(parsed.getMetadata()).containsEntry("encoding", "GB18030");
    }

    @Test
    void parsesPdfTextPerPage() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 700);
                stream.showText("Page one intelligence event");
                stream.endText();
            }
            document.save(output);
        }
        ParsedDocument parsed = new PdfDocumentParser().parse(file("report.pdf", "application/pdf", output.toByteArray()));
        assertThat(parsed.getFullText()).contains("Page one intelligence event");
        assertThat(parsed.getTextBlocks().get(0).sourceLocator()).isEqualTo("第 1 页");
    }

    @Test
    void parsesDocxParagraphAndTable() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (XWPFDocument document = new XWPFDocument()) {
            XWPFParagraph paragraph = document.createParagraph();
            paragraph.createRun().setText("文档情报段落");
            document.createTable(1, 2).getRow(0).getCell(0).setText("人物");
            document.getTables().get(0).getRow(0).getCell(1).setText("张三");
            document.write(output);
        }
        ParsedDocument parsed = new DocxDocumentParser().parse(file(
                "report.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", output.toByteArray()));
        assertThat(parsed.getTextBlocks()).hasSize(1);
        assertThat(parsed.getTables()).hasSize(1);
        assertThat(parsed.getTables().get(0).sourceLocator()).isEqualTo("表格 1");
    }

    private MockMultipartFile file(String name, String contentType, byte[] content) {
        return new MockMultipartFile("file", name, contentType, content);
    }
}
