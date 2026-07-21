package com.neu.intelligence.nlp;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class EntityInferencer {

    private static final Logger log = LoggerFactory.getLogger(EntityInferencer.class);

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${intelligence.deepseek.api.key:}")
    private String apiKey;

    @Value("${intelligence.deepseek.api.url:https://api.deepseek.com/chat/completions}")
    private String apiUrl;

    @Value("${intelligence.deepseek.api.model:deepseek-chat}")
    private String model;

    public String inferRelatedEntity(String contextText) {
        if (contextText == null || contextText.isEmpty()) {
            return null;
        }
        if (apiKey == null || apiKey.isBlank()) {
            return fallbackInfer(contextText);
        }

        try {
            String prompt = "从以下文本中提取最相关的一个实体（人名、国家、组织或地点），只返回实体名称，不要其他内容：\n\n" + contextText;

            String jsonRequest = "{\"model\":\"" + escapeJson(model) + "\",\"messages\":[{\"role\":\"user\",\"content\":\"" + escapeJson(prompt) + "\"}],\"temperature\":0.1,\"max_tokens\":50}";

            java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
            java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(apiUrl))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(jsonRequest))
                    .build();

            java.net.http.HttpResponse<String> response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                String responseBody = response.body();
                String content = extractContentFromResponse(responseBody);
                if (content != null && !content.trim().isEmpty()) {
                    log.info("Inferred entity: {}", content.trim());
                    return content.trim();
                }
            }
        } catch (Exception e) {
            log.error("Failed to infer entity: {}", e.getMessage());
        }

        return fallbackInfer(contextText);
    }

    private String fallbackInfer(String text) {
        String[] keywords = {"美国", "伊朗", "中国", "俄罗斯", "以色列", "联合国", "北约", "欧盟",
                           "德黑兰", "华盛顿", "北京", "莫斯科", "贝鲁特", "加沙",
                           "主席", "总统", "总理", "部长", "国务卿"};

        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return keyword;
            }
        }

        return null;
    }

    private String extractContentFromResponse(String responseBody) {
        try {
            com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(responseBody);
            com.fasterxml.jackson.databind.JsonNode choices = root.path("choices");
            if (choices.isArray() && choices.size() > 0) {
                com.fasterxml.jackson.databind.JsonNode message = choices.get(0).path("message");
                if (!message.isMissingNode()) {
                    return message.path("content").asText();
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse response: {}", e.getMessage());
        }
        return null;
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}
