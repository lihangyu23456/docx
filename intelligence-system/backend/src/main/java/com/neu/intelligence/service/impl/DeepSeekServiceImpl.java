package com.neu.intelligence.service.impl;

import com.neu.intelligence.service.DeepSeekService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class DeepSeekServiceImpl implements DeepSeekService {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekServiceImpl.class);

    @Value("${intelligence.deepseek.api.key}")
    private String apiKey;

    @Value("${intelligence.deepseek.api.url}")
    private String apiUrl;

    @Value("${intelligence.deepseek.api.model}")
    private String model;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(60))
            .build();

    @Override
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public String extractIntelligenceWithRelations(String text) {
        if (text == null || text.isEmpty()) {
            return "{\"entities\":{\"persons\":[],\"countries\":[],\"organizations\":[],\"locations\":[],\"times\":[]},\"relationships\":[],\"event\":\"\",\"eventDetail\":\"\",\"summary\":\"\"}";
        }
        if (!isConfigured()) {
            log.warn("DEEPSEEK_API_KEY is not configured; using local extraction fallback");
            return "{\"error\": \"DeepSeek API key is not configured\"}";
        }

        String prompt = buildPromptWithRelations(text);
        String jsonRequest = buildJsonRequest(prompt, 4096);

        log.info("DeepSeek API Request (with relations) - URL: {}, Model: {}", apiUrl, model);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonRequest))
                    .build();

            log.info("Sending request to DeepSeek API (with relations)...");
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());

            log.info("DeepSeek API Response Status: {}", response.statusCode());
            log.info("DeepSeek API Response Body: {}", response.body());

            if (response.statusCode() == 200) {
                String responseBody = response.body();
                String content = extractContentFromResponse(responseBody);
                log.info("Extracted content from response: {}", content);
                return content;
            } else {
                String error = "{\"error\": \"API Error: " + response.statusCode() + "\"}";
                log.error("DeepSeek API Error: {}", error);
                return error;
            }
        } catch (Exception e) {
            String error = "{\"error\": \"" + e.getMessage() + "\"}";
            log.error("DeepSeek API Exception: {}", e.getMessage(), e);
            return error;
        }
    }

    @Override
    public String extractIntelligence(String text) {
        if (text == null || text.isEmpty()) {
            return "{\"entities\":{\"persons\":[],\"countries\":[],\"organizations\":[],\"locations\":[],\"times\":[]},\"event\":\"\",\"eventDetail\":\"\",\"summary\":\"\"}";
        }
        if (!isConfigured()) {
            log.warn("DEEPSEEK_API_KEY is not configured; using local extraction fallback");
            return "{\"error\": \"DeepSeek API key is not configured\"}";
        }

        String prompt = buildPrompt(text);
        String jsonRequest = buildJsonRequest(prompt);

        log.info("DeepSeek API Request - URL: {}, Model: {}", apiUrl, model);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonRequest))
                    .build();

            log.info("Sending request to DeepSeek API...");
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());

            log.info("DeepSeek API Response Status: {}", response.statusCode());
            log.info("DeepSeek API Response Body: {}", response.body());

            if (response.statusCode() == 200) {
                String responseBody = response.body();
                String content = extractContentFromResponse(responseBody);
                log.info("Extracted content from response: {}", content);
                return content;
            } else {
                String error = "{\"error\": \"API Error: " + response.statusCode() + "\"}";
                log.error("DeepSeek API Error: {}", error);
                return error;
            }
        } catch (Exception e) {
            String error = "{\"error\": \"" + e.getMessage() + "\"}";
            log.error("DeepSeek API Exception: {}", e.getMessage(), e);
            return error;
        }
    }

    private String buildPromptWithRelations(String text) {
        String truncated = text.length() > 4000 ? text.substring(0, 4000) : text;
        return "你是一个专业情报分析师。请从以下文本中提取情报信息和实体关系，以JSON格式返回。\n\n" +
                "文本内容：\n" + truncated + "\n\n" +
                "请严格按照以下JSON格式返回（只返回JSON，不要其他内容）：\n" +
                "{\n" +
                "  \"entities\": {\n" +
                "    \"persons\": [\"人名列表\"],\n" +
                "    \"countries\": [\"国家列表\"],\n" +
                "    \"organizations\": [\"组织列表\"],\n" +
                "    \"locations\": [\"地点列表\"],\n" +
                "    \"times\": [\"时间列表\"]\n" +
                "  },\n" +
                "  \"relationships\": [\n" +
                "    {\n" +
                "      \"from\": \"实体A\",\n" +
                "      \"to\": \"实体B\",\n" +
                "      \"type\": \"关系类型\",\n" +
                "      \"evidence\": \"证据文本片段\",\n" +
                "      \"confidence\": 0.95\n" +
                "    }\n" +
                "  ],\n" +
                "  \"event\": \"整篇文档的核心事件\",\n" +
                "  \"eventDetail\": \"整篇文档的详细事件描述\",\n" +
                "  \"summary\": \"整篇文档的一句话情报摘要\",\n" +
                "  \"intelligenceItems\": [\n" +
                "    {\n" +
                "      \"persons\": [\"仅具体人名\"],\n" +
                "      \"countries\": [\"国家或政权\"],\n" +
                "      \"organizations\": [\"组织或机构\"],\n" +
                "      \"timeValue\": \"该事件发生时间\",\n" +
                "      \"location\": \"该事件发生地点\",\n" +
                "      \"event\": \"可独立检索的事件标题\",\n" +
                "      \"eventDetail\": \"人物在该时间地点做了什么\",\n" +
                "      \"summary\": \"该条情报的一句话摘要\",\n" +
                "      \"evidence\": \"支持该条情报的原文片段\"\n" +
                "    }\n" +
                "  ]\n" +
                "}\n\n" +
                "关系类型限定为以下一种：\n" +
                "- opposes: 对立/反对关系（如伊朗反对美国）\n" +
                "- allies_with: 盟友/合作关系（如美国与以色列）\n" +
                "- mentions: 提及关系（如文本中提到）\n" +
                "- targets: 针对/打击关系（如美国针对伊朗）\n" +
                "- located_in: 位于关系（如波斯湾位于海湾地区）\n" +
                "- part_of: 部分归属关系（如外交部是伊朗的一部分）\n" +
                "- belongs_to: 归属关系（如张三属于外交部）\n" +
                "- causes: 因果关系（如制裁导致紧张）\n" +
                "- responds_to: 回应关系（如伊朗回应美国）\n" +
                "- reports_to: 汇报关系\n" +
                "- related_to: 一般关联（无法归类时使用）\n\n" +
                "抽取规则：\n" +
                "1. 只提取文中明确提到的实体\n" +
                "2. 从实体中找出具有语义关系的实体对\n" +
                "3. relationships数组可以为空，但不能省略\n" +
                "4. confidence为0-1之间的置信度\n" +
                "5. evidence为文本中支持该关系的原文片段\n" +
                "6. intelligenceItems按独立事件拆分；同一文档有多个时间、地点或事件时必须生成多项\n" +
                "7. 不得把国家、地区或组织放入persons，persons只能包含具体自然人\n" +
                "8. 每一项必须能够独立表达（人物/主体、时间、地点、事件），未知字段返回空字符串或空数组\n" +
                "9. 对报告、教材、讲义等非新闻文档，提取其中可验证的关键事实、能力、指标、结论和主体关系作为情报事项，不得只复述章节标题\n" +
                "10. 封面、页眉、出版日期或课程日期不得自动当作事件发生时间；只有与具体事实明确关联时才填写时间\n" +
                "11. summary和event必须包含原文中的实质信息，禁止仅返回文件名、目录标题或章节编号\n" +
                "12. 每个文本分块最多返回6条最重要的intelligenceItems和12条最重要的relationships，避免重复或低价值关系";
    }

    private String buildPrompt(String text) {
        String truncated = text.length() > 3000 ? text.substring(0, 3000) : text;
        return "你是一个专业情报分析师。请从以下文本中提取情报信息，以JSON格式返回。\n\n" +
                "文本内容：\n" + truncated + "\n\n" +
                "请严格按照以下JSON格式返回（只返回JSON，不要其他内容）：\n" +
                "{\n" +
                "  \"entities\": {\n" +
                "    \"persons\": [\"人名列表\"],\n" +
                "    \"countries\": [\"国家列表\"],\n" +
                "    \"organizations\": [\"组织列表\"],\n" +
                "    \"locations\": [\"地点列表\"],\n" +
                "    \"times\": [\"时间列表\"]\n" +
                "  },\n" +
                "  \"event\": \"简短事件描述（20字内）\",\n" +
                "  \"eventDetail\": \"详细事件描述（100字内）\",\n" +
                "  \"summary\": \"一句话摘要\"\n" +
                "}\n\n" +
                "抽取规则：\n" +
                "1. 只提取文中明确提到的实体\n" +
                "2. persons为国家领导人、具体个人等\n" +
                "3. countries为伊朗、美国、中国等国家\n" +
                "4. organizations为联合国、北约、伊朗外交部等组织\n" +
                "5. locations为城市、地区等具体地点\n" +
                "6. times为时间信息\n" +
                "7. event为简短事件描述";
    }

    private String buildJsonRequest(String prompt, int maxTokens) {
        return "{\n" +
                "  \"model\": \"" + model + "\",\n" +
                "  \"messages\": [\n" +
                "    {\"role\": \"user\", \"content\": \"" + escapeJson(prompt) + "\"}\n" +
                "  ],\n" +
                "  \"temperature\": 0.1,\n" +
                "  \"response_format\": {\"type\": \"json_object\"},\n" +
                "  \"max_tokens\": " + maxTokens + "\n" +
                "}";
    }

    private String buildJsonRequest(String prompt) {
        return buildJsonRequest(prompt, 1000);
    }

    private String extractContentFromResponse(String responseBody) {
        try {
            com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(responseBody);
            com.fasterxml.jackson.databind.JsonNode choices = root.path("choices");
            if (choices.isArray() && choices.size() > 0) {
                com.fasterxml.jackson.databind.JsonNode message = choices.get(0).path("message");
                if (!message.isMissingNode()) {
                    String content = message.path("content").asText();
                    return content;
                }
            }
            log.warn("Could not find content in response: {}", responseBody);
            return "{\"error\": \"Could not parse response\"}";
        } catch (Exception e) {
            log.error("Failed to parse response: {}", e.getMessage(), e);
            return "{\"error\": \"" + e.getMessage() + "\"}";
        }
    }

    private com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}
