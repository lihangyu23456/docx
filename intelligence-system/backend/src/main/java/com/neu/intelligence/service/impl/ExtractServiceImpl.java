package com.neu.intelligence.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.neu.intelligence.dto.ExtractResultDTO;
import com.neu.intelligence.entity.IntelligenceAttachment;
import com.neu.intelligence.entity.IntelligenceItem;
import com.neu.intelligence.entity.IntelligenceRecord;
import com.neu.intelligence.mapper.IntelligenceAttachmentMapper;
import com.neu.intelligence.mapper.IntelligenceItemMapper;
import com.neu.intelligence.mapper.IntelligenceRecordMapper;
import com.neu.intelligence.nlp.EntityInferencer;
import com.neu.intelligence.nlp.NlpExtractor;
import com.neu.intelligence.parser.DocumentParser;
import com.neu.intelligence.parser.DocumentParserRegistry;
import com.neu.intelligence.parser.ParsedDocument;
import com.neu.intelligence.service.EntityService;
import com.neu.intelligence.service.ExtractService;
import com.neu.intelligence.service.IntelligenceItemService;
import org.apache.poi.xwpf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class ExtractServiceImpl implements ExtractService {

    private static final Logger log = LoggerFactory.getLogger(ExtractServiceImpl.class);
    private static final Set<String> KNOWN_COUNTRIES = Set.of(
            "中国", "美国", "俄罗斯", "英国", "法国", "德国", "日本", "韩国", "朝鲜",
            "印度", "巴基斯坦", "伊朗", "伊拉克", "以色列", "土耳其", "叙利亚", "乌克兰",
            "加拿大", "澳大利亚", "巴西", "沙特阿拉伯", "阿联酋", "卡塔尔", "埃及",
            "越南", "菲律宾", "印度尼西亚", "马来西亚", "新加坡", "泰国");

    @Autowired
    private IntelligenceRecordMapper recordMapper;

    @Autowired
    private IntelligenceAttachmentMapper attachmentMapper;

    @Autowired
    private IntelligenceItemMapper itemMapper;

    @Autowired
    private NlpExtractor nlpExtractor;

    @Autowired
    private EntityInferencer entityInferencer;

    @Autowired
    private EntityService entityService;

    @Autowired
    private IntelligenceItemService itemService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DocumentParserRegistry parserRegistry;

    @Value("${intelligence.upload.source-dir:uploads/source}")
    private String sourceDir;

    @Value("${intelligence.upload.attachment-dir:uploads/attachments}")
    private String attachmentDir;

    @Override
    @Transactional
    public ExtractResultDTO extractFromWord(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".docx")) {
            throw new IllegalArgumentException("该兼容接口仅支持 .docx 格式，请使用统一文档导入接口");
        }
        return extractDocument(file);
    }

    @Override
    @Transactional
    public ExtractResultDTO extractDocument(MultipartFile file) {
        try {
            String originalFilename = file.getOriginalFilename();
            if (file.isEmpty()) {
                throw new IllegalArgumentException("上传文件不能为空");
            }
            DocumentParser parser = parserRegistry.resolve(originalFilename);
            String fileHash = sha256(file.getBytes());
            QueryWrapper<IntelligenceRecord> duplicateQuery = new QueryWrapper<>();
            duplicateQuery.eq("file_hash", fileHash).last("LIMIT 1");
            IntelligenceRecord duplicate = recordMapper.selectOne(duplicateQuery);
            if (duplicate != null) {
                throw new IllegalArgumentException("该文件已导入，记录 ID: " + duplicate.getId());
            }

            ParsedDocument parsedDocument = parser.parse(file);
            String savedPath = saveSourceFile(file);
            String textContent = parsedDocument.getFullText();

            NlpExtractor.ExtractionResultWithRelations extractionResult = nlpExtractor.extractWithRelations(textContent);

            List<String> persons = new ArrayList<>();
            List<String> countries = new ArrayList<>();
            List<String> organizations = new ArrayList<>();
            List<String> locations = new ArrayList<>();
            List<String> times = new ArrayList<>();
            String timeValue = null;
            String location = null;
            String event = null;
            String eventDetail = null;
            String summary = null;

            if (extractionResult != null && extractionResult.getResult() != null) {
                NlpExtractor.ExtractionResult result = extractionResult.getResult();

                if (result.getEntities() != null) {
                    if (result.getEntities().getPersons() != null) {
                        persons.addAll(result.getEntities().getPersons());
                    }
                    if (result.getEntities().getCountries() != null) {
                        countries.addAll(result.getEntities().getCountries());
                    }
                    if (result.getEntities().getOrganizations() != null) {
                        organizations.addAll(result.getEntities().getOrganizations());
                    }
                    if (result.getEntities().getLocations() != null) {
                        locations.addAll(result.getEntities().getLocations());
                        location = String.join("; ", result.getEntities().getLocations());
                    }
                    if (result.getEntities().getTimes() != null) {
                        times.addAll(result.getEntities().getTimes());
                        timeValue = String.join("; ", result.getEntities().getTimes());
                    }
                }

                event = result.getEvent();
                eventDetail = result.getEventDetail();
                summary = result.getSummary();
                if ((event == null || event.isEmpty()) && result.getEventDetail() != null) {
                    event = result.getEventDetail();
                }

                log.info("Extracted entities: persons={}, countries={}, orgs={}, location={}, time={}",
                        persons, countries, organizations, location, timeValue);
                log.info("Extracted relationships: {}", extractionResult.getRelationships().size());
            } else {
                log.warn("DeepSeek extraction unavailable or returned empty, falling back to local regex extraction");
                FallbackResult fb = fallbackExtract(textContent);
                persons.addAll(fb.persons);
                locations.addAll(fb.locations);
                times.addAll(fb.times);
                timeValue = fb.timeValue;
                location = fb.location;
                event = fb.event;
                eventDetail = fb.event;
                summary = fb.event;
                log.info("Fallback extracted: persons={}, locations={}, times={}, location={}, time={}, event={}",
                        persons, locations, times, location, timeValue, event);
            }

            moveCountriesOutOfPersons(persons, countries);
            locations = sanitizeLocations(locations);
            location = locations.isEmpty() ? null : String.join("; ", locations);

            IntelligenceRecord record = new IntelligenceRecord();
            record.setSourceFile(originalFilename);
            record.setDocumentPath(savedPath);
            record.setPersons(objectMapper.writeValueAsString(persons));
            record.setTimeValue(timeValue);
            record.setLocation(location);
            record.setEvent(event);
            record.setEventDetail(eventDetail);
            record.setSummary(summary);
            record.setRawText(textContent.length() > 5000 ? textContent.substring(0, 5000) : textContent);
            record.setDocumentType(parser.documentType());
            record.setMimeType(firstNonBlank(file.getContentType(), mimeTypeFor(parser.documentType())));
            record.setFileHash(fileHash);
            record.setParserVersion(parser.parserVersion());
            record.setParseStatus(extractionResult == null ? "PARSED_ONLY" : "COMPLETED");
            record.setParseError(extractionResult == null
                    ? "未完成 AI 情报分析：" + firstNonBlank(nlpExtractor.getLastAnalysisError(), "模型调用失败")
                        + "；当前结果来自本地规则兜底"
                    : null);

            recordMapper.insert(record);

            List<IntelligenceItem> savedItems = saveIntelligenceItems(
                    record.getId(), extractionResult, persons, countries, organizations,
                    location, timeValue, event, eventDetail, summary, textContent);
            assignSourceLocators(savedItems, parsedDocument.getTextBlocks());

            if (extractionResult != null && extractionResult.getRelationships() != null) {
                entityService.processRecordWithEntitiesAndRelations(
                        record.getId(),
                        objectMapper.writeValueAsString(persons),
                        objectMapper.writeValueAsString(countries),
                        objectMapper.writeValueAsString(organizations),
                        location,
                        timeValue,
                        textContent,
                        extractionResult.getRelationships(),
                        record.getId()
                );
            }

            int attachmentCount = 0;

            Path uploadBase = Paths.get(attachmentDir).toAbsolutePath().normalize();
            Path recordAttachmentDir = uploadBase.resolve(record.getId().toString());
            if (!Files.exists(recordAttachmentDir)) {
                Files.createDirectories(recordAttachmentDir);
            }

            for (ParsedDocument.ParsedTable table : parsedDocument.getTables()) {
                    try {
                        String tableFileName = UUID.randomUUID() + ".csv";
                        Path tablePath = recordAttachmentDir.resolve(tableFileName);
                        saveTableAsCsv(table.rows(), tablePath);

                        String relatedEntity = table.context() != null && !table.context().isEmpty()
                                ? entityInferencer.inferRelatedEntity(table.context())
                                : null;

                        IntelligenceAttachment att = new IntelligenceAttachment();
                        att.setRecordId(record.getId());
                        att.setItemId(findRelatedItemId(relatedEntity, savedItems));
                        att.setType("table");
                        att.setFileName(tableFileName);
                        att.setFilePath(tablePath.toString());
                        att.setRelatedEntity(relatedEntity);
                        att.setSourceLocator(table.sourceLocator());
                        attachmentMapper.insert(att);
                        attachmentCount++;
                        log.info("Saved table: {} with relatedEntity: {}", tableFileName, relatedEntity);
                    } catch (Exception e) {
                        log.error("Failed to save table: {}", e.getMessage());
                    }
            }

            Set<String> savedPictureSignatures = new HashSet<>();
            for (int idx = 0; idx < parsedDocument.getImages().size(); idx++) {
                ParsedDocument.ParsedImage picture = parsedDocument.getImages().get(idx);
                try {
                    String signature = computePictureSignature(picture.data(), picture.contentType());

                    if (savedPictureSignatures.contains(signature)) {
                        log.info("Skipped duplicate picture: {}", signature);
                        continue;
                    }
                    savedPictureSignatures.add(signature);

                    String ext = getPictureExtension(picture.contentType());
                    if (ext == null) {
                        ext = ".png";
                    }

                    String pictureFileName = UUID.randomUUID() + ext;
                    Path picturePath = recordAttachmentDir.resolve(pictureFileName);
                    Files.write(picturePath, picture.data());

                    String relatedEntity = null;
                    if (picture.context() != null && !picture.context().isEmpty()) {
                        relatedEntity = entityInferencer.inferRelatedEntity(picture.context());
                    }

                    if (relatedEntity == null && textContent != null && !textContent.isEmpty()) {
                        relatedEntity = entityInferencer.inferRelatedEntity(textContent);
                    }

                    IntelligenceAttachment att = new IntelligenceAttachment();
                    att.setRecordId(record.getId());
                    att.setItemId(findRelatedItemId(relatedEntity, savedItems));
                    att.setType("image");
                    att.setFileName(pictureFileName);
                    att.setFilePath(picturePath.toString());
                    att.setRelatedEntity(relatedEntity);
                    att.setSourceLocator(picture.sourceLocator());
                    attachmentMapper.insert(att);
                    attachmentCount++;
                    log.info("Saved picture[{}]: {} ({} bytes) context='{}' relatedEntity='{}'",
                            idx, pictureFileName, picture.data().length,
                            picture.context() != null ? picture.context().substring(0, Math.min(20, picture.context().length())) : "none",
                            relatedEntity);
                } catch (Exception e) {
                    log.error("Failed to save picture: {}", e.getMessage());
                }
            }

            ExtractResultDTO result = new ExtractResultDTO();
            result.setRecordId(record.getId());
            result.setSourceFile(originalFilename);
            result.setPersons(persons);
            result.setTimeValue(timeValue);
            result.setLocation(location);
            result.setEvent(event);
            result.setEventDetail(eventDetail);
            result.setSummary(summary);
            result.setRawText(record.getRawText());
            result.setAttachmentCount(attachmentCount);
            result.setItems(itemService.listByRecordId(record.getId()));
            result.setDocumentType(record.getDocumentType());
            result.setMimeType(record.getMimeType());
            result.setParseStatus(record.getParseStatus());
            result.setParseError(record.getParseError());

            return result;
        } catch (Exception e) {
            throw new RuntimeException("文档导入失败: " + e.getMessage(), e);
        }
    }

    private List<IntelligenceItem> saveIntelligenceItems(
            Long recordId,
            NlpExtractor.ExtractionResultWithRelations extractionResult,
            List<String> persons,
            List<String> countries,
            List<String> organizations,
            String location,
            String timeValue,
            String event,
            String eventDetail,
            String summary,
            String evidence) throws Exception {
        List<NlpExtractor.IntelligenceItemData> extractedItems = null;
        if (extractionResult != null && extractionResult.getResult() != null) {
            extractedItems = extractionResult.getResult().getIntelligenceItems();
        }

        if (extractedItems == null || extractedItems.isEmpty()) {
            NlpExtractor.IntelligenceItemData fallback = new NlpExtractor.IntelligenceItemData();
            fallback.setPersons(persons);
            fallback.setCountries(countries);
            fallback.setOrganizations(organizations);
            fallback.setLocation(location);
            fallback.setTimeValue(timeValue);
            fallback.setEvent(event);
            fallback.setEventDetail(eventDetail);
            fallback.setSummary(summary);
            fallback.setEvidence(limit(evidence, 2000));
            extractedItems = Collections.singletonList(fallback);
        }

        List<IntelligenceItem> saved = new ArrayList<>();
        int order = 1;
        for (NlpExtractor.IntelligenceItemData source : extractedItems) {
            if (source == null || isBlank(source.getEvent())) continue;

            List<String> itemPersons = new ArrayList<>(safeList(source.getPersons()));
            List<String> itemCountries = new ArrayList<>(safeList(source.getCountries()));
            moveCountriesOutOfPersons(itemPersons, itemCountries);
            List<String> itemLocations = sanitizeLocations(splitValues(source.getLocation()));
            String itemLocation = itemLocations.isEmpty() ? null : String.join("; ", itemLocations);

            IntelligenceItem item = new IntelligenceItem();
            item.setRecordId(recordId);
            item.setItemOrder(order++);
            item.setPersons(objectMapper.writeValueAsString(itemPersons));
            item.setTimeValue(source.getTimeValue());
            item.setLocation(itemLocation);
            item.setEvent(source.getEvent());
            item.setEventDetail(firstNonBlank(source.getEventDetail(), source.getEvent()));
            item.setSummary(firstNonBlank(source.getSummary(), source.getEvent()));
            item.setEvidence(limit(source.getEvidence(), 3000));
            itemMapper.insert(item);

            insertItemEntities(item.getId(), itemPersons, "person");
            insertItemEntities(item.getId(), itemCountries, "country");
            insertItemEntities(item.getId(), safeList(source.getOrganizations()), "organization");
            insertItemEntities(item.getId(), itemLocations, "location");
            insertDelimitedEntity(item.getId(), source.getTimeValue(), "time");
            saved.add(item);
        }

        if (saved.isEmpty()) {
            IntelligenceItem fallback = new IntelligenceItem();
            fallback.setRecordId(recordId);
            fallback.setItemOrder(1);
            fallback.setPersons(objectMapper.writeValueAsString(safeList(persons)));
            fallback.setTimeValue(timeValue);
            fallback.setLocation(location);
            fallback.setEvent(firstNonBlank(event, "未提取事件"));
            fallback.setEventDetail(eventDetail);
            fallback.setSummary(firstNonBlank(summary, event));
            fallback.setEvidence(limit(evidence, 3000));
            itemMapper.insert(fallback);
            insertItemEntities(fallback.getId(), safeList(persons), "person");
            insertItemEntities(fallback.getId(), safeList(countries), "country");
            insertItemEntities(fallback.getId(), safeList(organizations), "organization");
            insertDelimitedEntity(fallback.getId(), location, "location");
            insertDelimitedEntity(fallback.getId(), timeValue, "time");
            saved.add(fallback);
        }
        return saved;
    }

    private void insertItemEntities(Long itemId, List<String> values, String type) {
        for (String value : values) {
            if (!isBlank(value)) itemMapper.insertEntity(itemId, value.trim(), type);
        }
    }

    private void insertDelimitedEntity(Long itemId, String value, String type) {
        if (isBlank(value)) return;
        insertItemEntities(itemId, Arrays.asList(value.split("[;,；，]")), type);
    }

    private void moveCountriesOutOfPersons(List<String> persons, List<String> countries) {
        Iterator<String> iterator = persons.iterator();
        while (iterator.hasNext()) {
            String value = iterator.next();
            if (KNOWN_COUNTRIES.contains(value)) {
                iterator.remove();
                if (!countries.contains(value)) countries.add(value);
            }
        }
    }

    private List<String> splitValues(String value) {
        if (isBlank(value)) return Collections.emptyList();
        return Arrays.asList(value.split("[;,；，]"));
    }

    private List<String> sanitizeLocations(Collection<String> candidates) {
        Set<String> results = new LinkedHashSet<>();
        for (String raw : candidates) {
            if (raw == null) continue;
            String value = raw.trim()
                    .replaceFirst("^(?:并|还|同时)?(?:呼吁|敦促|有关|针对|位于|前往|抵达|袭击|部署在|发生在|在|于|从|向)", "")
                    .trim();
            if (value.length() < 2 || value.length() > 20) continue;
            if (KNOWN_COUNTRIES.contains(value)) continue;
            if (value.matches(".*(?:不会|表示|维护|违反|实现|避免|加剧|唯一途径|共同|有关|呼吁|敦促).*$")) continue;
            if (!value.matches(".*(?:省|市|县|区|州|岛|半岛|海峡|海域|湾|港|机场|基地|边境|地区)$")) continue;
            if ("海湾".equals(value) || "地区".equals(value)) continue;
            results.add(value);
        }
        return new ArrayList<>(results);
    }

    private Long findRelatedItemId(String relatedEntity, List<IntelligenceItem> items) {
        if (items == null || items.isEmpty()) return null;
        if (items.size() == 1) return items.get(0).getId();
        if (!isBlank(relatedEntity)) {
            for (IntelligenceItem item : items) {
                if (contains(item.getPersons(), relatedEntity)
                        || contains(item.getLocation(), relatedEntity)
                        || contains(item.getTimeValue(), relatedEntity)
                        || contains(item.getEvent(), relatedEntity)
                        || contains(item.getEvidence(), relatedEntity)) {
                    return item.getId();
                }
            }
        }
        return null;
    }

    private boolean contains(String value, String expected) {
        return value != null && expected != null && value.contains(expected);
    }

    private List<String> safeList(List<String> values) {
        return values == null ? Collections.emptyList() : values;
    }

    private String firstNonBlank(String first, String second) {
        return isBlank(first) ? second : first;
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) return value;
        return value.substring(0, maxLength);
    }

    private void assignSourceLocators(List<IntelligenceItem> items, List<ParsedDocument.TextBlock> blocks) {
        for (IntelligenceItem item : items) {
            String evidence = item.getEvidence();
            ParsedDocument.TextBlock best = null;
            int bestScore = 0;
            for (ParsedDocument.TextBlock block : blocks) {
                int score = overlapScore(evidence, block.text());
                if (score > bestScore) {
                    bestScore = score;
                    best = block;
                }
            }
            if (best == null && !blocks.isEmpty()) best = blocks.get(0);
            if (best != null) {
                item.setSourceLocator(best.sourceLocator());
                itemMapper.updateById(item);
            }
        }
    }

    private int overlapScore(String evidence, String block) {
        if (isBlank(evidence) || isBlank(block)) return 0;
        if (evidence.contains(block)) return Math.min(block.length(), 500);
        if (block.contains(evidence)) return Math.min(evidence.length(), 500);
        String[] fragments = evidence.split("[。！？!?；;\\n]");
        int score = 0;
        for (String fragment : fragments) {
            String value = fragment.trim();
            if (value.length() >= 6 && block.contains(value)) score += value.length();
        }
        return score;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String findNearestNonEmptyContext(int elementIndex, List<ElementInfo> elementInfos) {
        if (elementInfos == null || elementInfos.isEmpty()) {
            return null;
        }

        int bestIndex = -1;
        int minDistance = Integer.MAX_VALUE;

        for (int i = 0; i < elementInfos.size(); i++) {
            ElementInfo info = elementInfos.get(i);
            if ("paragraph".equals(info.type) && info.text != null && !info.text.trim().isEmpty()) {
                int distance = Math.abs(i - elementIndex);
                if (distance < minDistance) {
                    minDistance = distance;
                    bestIndex = i;
                }
            }
        }

        if (bestIndex >= 0) {
            return elementInfos.get(bestIndex).text;
        }
        return null;
    }

    private FallbackResult fallbackExtract(String text) {
        FallbackResult result = new FallbackResult();
        if (text == null || text.isEmpty()) {
            return result;
        }

        // 时间：常见日期 / 年份模式
        Pattern timePattern = Pattern.compile(
                "(?:\\d{4}年\\d{1,2}月\\d{1,2}日|\\d{4}年\\d{1,2}月|\\d{4}年|"
                        + "\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}|\\d{1,2}月\\d{1,2}日|"
                        + "当地时间\\d{1,2}日|过去(?:数|\\d+)日|近日|当天|当日|近几日|近几天|"
                        + "20\\d{2}年|\\d{4}年)",
                Pattern.CASE_INSENSITIVE);
        Matcher timeMatcher = timePattern.matcher(text);
        Set<String> timeSet = new LinkedHashSet<>();
        while (timeMatcher.find()) {
            timeSet.add(timeMatcher.group().trim());
        }
        result.times.addAll(timeSet);
        if (!timeSet.isEmpty()) {
            result.timeValue = String.join("; ", timeSet);
        }

        // 地点采用保守提取。无法确认时留空，避免把包含“在/于”的整句当成地点。
        Pattern locPattern = Pattern.compile(
                "(?:在|于|至|从|前往|抵达|位于|部署在|发生在)"
                        + "([\\u4e00-\\u9fa5]{2,12}(?:省|市|县|区|州|岛|半岛|海峡|海域|湾|港|机场|基地|边境|地区))");
        Matcher locMatcher = locPattern.matcher(text);
        Set<String> locSet = new LinkedHashSet<>();
        while (locMatcher.find()) {
            locSet.add(locMatcher.group(1).trim());
        }
        result.locations.addAll(sanitizeLocations(locSet));
        if (!result.locations.isEmpty()) {
            result.location = String.join("; ", result.locations);
        }

        // 人名：姓名 + 职务 / 称谓
        Pattern personPattern = Pattern.compile(
                "([\\u4e00-\\u9fa5]{2,4})(总统|主席|总理|首相|部长|将军|司令|发言人|代表|大使|书记|市长|省长|国王|亲王|外长|国防部长)");
        Matcher personMatcher = personPattern.matcher(text);
        Set<String> personSet = new LinkedHashSet<>();
        while (personMatcher.find()) {
            String candidate = personMatcher.group(1).trim();
            if (!KNOWN_COUNTRIES.contains(candidate)) personSet.add(candidate);
        }
        result.persons.addAll(personSet);

        // 事件：取首段非空文本作为摘要候选
        String trimmed = text.trim();
        if (!trimmed.isEmpty()) {
            int end = trimmed.indexOf('\n');
            String firstLine = end > 0 ? trimmed.substring(0, end) : trimmed;
            result.event = firstLine.length() > 200 ? firstLine.substring(0, 200) : firstLine;
        }

        return result;
    }

    private static class FallbackResult {
        List<String> persons = new ArrayList<>();
        List<String> locations = new ArrayList<>();
        List<String> times = new ArrayList<>();
        String timeValue;
        String location;
        String event;
    }

    private String computePictureSignature(byte[] data, String contentType) {
        return data.length + "_" + contentType;
    }

    private List<ExtractedPicture> extractWpsImages(InputStream fileInputStream) {
        List<ExtractedPicture> pictures = new ArrayList<>();
        try {
            byte[] docBytes = fileInputStream.readAllBytes();
            ByteArrayInputStream bais = new ByteArrayInputStream(docBytes);

            java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(bais);
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String entryName = entry.getName().toLowerCase();
                if (entryName.contains("/media/") || entryName.contains("image") ||
                        entryName.endsWith(".emz") || entryName.endsWith(".wmf") ||
                        entryName.endsWith(".png") || entryName.endsWith(".jpg") ||
                        entryName.endsWith(".jpeg") || entryName.endsWith(".gif") ||
                        entryName.endsWith(".bmp")) {

                    log.info("WPS/ZIP: Found entry: {}", entryName);
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    byte[] buffer = new byte[4096];
                    int len;
                    while ((len = zis.read(buffer)) > 0) {
                        baos.write(buffer, 0, len);
                    }
                    byte[] data = baos.toByteArray();

                    if (data.length > 0) {
                        String contentType = "image/png";
                        if (entryName.endsWith(".jpg") || entryName.endsWith(".jpeg")) {
                            contentType = "image/jpeg";
                        } else if (entryName.endsWith(".gif")) {
                            contentType = "image/gif";
                        } else if (entryName.endsWith(".bmp")) {
                            contentType = "image/bmp";
                        } else if (entryName.endsWith(".emz") || entryName.endsWith(".wmf")) {
                            contentType = "image/wmf";
                        }

                        pictures.add(new ExtractedPicture(data, contentType, null, -1));
                        log.info("  Added WPS picture: {} ({} bytes)", entryName, data.length);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract WPS images: {}", e.getMessage());
        }
        return pictures;
    }

    @Override
    public List<ExtractResultDTO> batchExtract(List<MultipartFile> files) {
        List<ExtractResultDTO> results = new ArrayList<>();
        for (MultipartFile file : files) {
            results.add(extractDocument(file));
        }
        return results;
    }

    private String saveSourceFile(MultipartFile file) throws Exception {
        Path uploadBase = Paths.get(sourceDir).toAbsolutePath().normalize();
        if (!Files.exists(uploadBase)) {
            Files.createDirectories(uploadBase);
        }
        String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path filePath = uploadBase.resolve(filename);
        Files.copy(file.getInputStream(), filePath);
        return filePath.toString();
    }

    private String extractTableText(XWPFTable table) {
        StringBuilder sb = new StringBuilder();
        for (XWPFTableRow row : table.getRows()) {
            for (XWPFTableCell cell : row.getTableCells()) {
                sb.append(cell.getText()).append(" | ");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private void saveTableAsCsv(List<List<String>> rows, Path filePath) throws Exception {
        StringBuilder csv = new StringBuilder();
        for (List<String> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) csv.append(",");
                String cellText = row.get(i);
                csv.append("\"").append(escapeCsv(cellText)).append("\"");
            }
            csv.append("\n");
        }
        Files.writeString(filePath, csv.toString(), StandardCharsets.UTF_8);
    }

    private String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (Exception e) {
            throw new IllegalStateException("无法计算文件哈希", e);
        }
    }

    private String mimeTypeFor(String documentType) {
        return switch (documentType) {
            case "DOCX" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "PDF" -> "application/pdf";
            case "TXT" -> "text/plain";
            default -> "application/octet-stream";
        };
    }

    private String escapeCsv(String text) {
        if (text == null) return "";
        return text.replace("\"", "\"\"");
    }

    private String getPictureExtension(String contentType) {
        switch (contentType) {
            case "image/png": return ".png";
            case "image/jpeg": return ".jpg";
            case "image/jpg": return ".jpg";
            case "image/gif": return ".gif";
            case "image/bmp": return ".bmp";
            case "image/wmf": return ".wmf";
            case "image/x-wmf": return ".wmf";
            default: return ".png";
        }
    }

    private static class ElementInfo {
        int index;
        String type;
        String text;
        Object element;

        ElementInfo(int index, String type, String text, Object element) {
            this.index = index;
            this.type = type;
            this.text = text;
            this.element = element;
        }
    }

    private static class ExtractedPicture {
        byte[] data;
        String contentType;
        String contextText;
        int elementIndex;

        ExtractedPicture(byte[] data, String contentType, String contextText, int elementIndex) {
            this.data = data;
            this.contentType = contentType;
            this.contextText = contextText;
            this.elementIndex = elementIndex;
        }
    }
}
