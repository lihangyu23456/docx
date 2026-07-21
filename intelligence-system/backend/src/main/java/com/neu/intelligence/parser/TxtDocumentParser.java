package com.neu.intelligence.parser;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

@Component
public class TxtDocumentParser implements DocumentParser {
    private static final Charset GB18030 = Charset.forName("GB18030");

    @Override public boolean supports(String extension) { return "txt".equals(extension); }

    @Override
    public ParsedDocument parse(MultipartFile file) throws Exception {
        byte[] bytes = file.getBytes();
        DecodedText decoded = decode(bytes);
        ParsedDocument result = new ParsedDocument();
        result.getMetadata().put("encoding", decoded.charset());
        String[] paragraphs = decoded.text().replace("\r\n", "\n").replace('\r', '\n').split("\n\\s*\n|\n");
        int paragraph = 1;
        for (String value : paragraphs) {
            if (!value.isBlank()) result.getTextBlocks().add(new ParsedDocument.TextBlock(value.trim(), "段落 " + paragraph++));
        }
        if (result.getTextBlocks().isEmpty()) throw new IllegalArgumentException("TXT 文档没有可解析文本");
        return result;
    }

    private DecodedText decode(byte[] bytes) throws CharacterCodingException {
        if (bytes.length >= 3 && bytes[0] == (byte) 0xef && bytes[1] == (byte) 0xbb && bytes[2] == (byte) 0xbf) {
            return new DecodedText(new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8), "UTF-8 BOM");
        }
        try {
            String utf8 = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
            return new DecodedText(utf8, "UTF-8");
        } catch (CharacterCodingException ignored) {
            String gb = GB18030.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
            return new DecodedText(gb, "GB18030");
        }
    }

    @Override public String documentType() { return "TXT"; }
    @Override public String parserVersion() { return "txt-1.0"; }
    private record DecodedText(String text, String charset) {}
}
