package com.neu.intelligence.parser;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;

@Component
public class PdfDocumentParser implements DocumentParser {
    @Override public boolean supports(String extension) { return "pdf".equals(extension); }

    @Override
    public ParsedDocument parse(MultipartFile file) throws Exception {
        ParsedDocument result = new ParsedDocument();
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            result.getMetadata().put("pageCount", String.valueOf(document.getNumberOfPages()));
            for (int index = 0; index < document.getNumberOfPages(); index++) {
                int pageNumber = index + 1;
                stripper.setStartPage(pageNumber);
                stripper.setEndPage(pageNumber);
                String text = stripper.getText(document).trim();
                if (!text.isBlank()) result.getTextBlocks().add(new ParsedDocument.TextBlock(text, "第 " + pageNumber + " 页"));
                extractImages(document.getPage(index), pageNumber, text, result);
            }
        }
        if (result.getTextBlocks().isEmpty()) {
            throw new IllegalArgumentException("PDF 未检测到可提取文本，扫描型 PDF 暂不支持，请先进行 OCR");
        }
        return result;
    }

    private void extractImages(PDPage page, int pageNumber, String context, ParsedDocument result) throws Exception {
        if (page.getResources() == null) return;
        for (COSName name : page.getResources().getXObjectNames()) {
            PDXObject object = page.getResources().getXObject(name);
            if (object instanceof PDImageXObject image) {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                ImageIO.write(image.getImage(), "png", output);
                result.getImages().add(new ParsedDocument.ParsedImage(
                        output.toByteArray(), "image/png", context, "第 " + pageNumber + " 页"));
            }
        }
    }

    @Override public String documentType() { return "PDF"; }
    @Override public String parserVersion() { return "pdfbox-3.0"; }
}
