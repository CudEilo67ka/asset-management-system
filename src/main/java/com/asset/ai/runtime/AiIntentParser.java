package com.asset.ai.runtime;

import com.asset.common.BusinessException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiIntentParser {
    private final ObjectMapper objectMapper;

    public AiStructuredIntent parse(String content, Set<String> allowedToolNames) {
        if (content == null || content.isBlank()) {
            throw new BusinessException(422, "模型未返回结构化意图");
        }
        try {
            JsonNode root = objectMapper.readTree(stripCodeFence(content));
            if (root == null || !root.isObject()) {
                throw invalid();
            }
            JsonNode toolNode = root.get("tool");
            JsonNode inputNode = root.get("input");
            if (toolNode == null || !toolNode.isTextual() || toolNode.asText().isBlank()
                || inputNode == null || !inputNode.isObject()) {
                throw invalid();
            }
            String toolName = toolNode.asText().trim();
            if (allowedToolNames == null || !allowedToolNames.contains(toolName)) {
                throw new BusinessException(422, "模型选择了不可用 Tool");
            }
            Map<String, Object> input = objectMapper.convertValue(inputNode, new TypeReference<>() {});
            return new AiStructuredIntent(toolName, input);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(422, "模型结构化意图格式无效");
        }
    }

    private String stripCodeFence(String content) {
        String value = content.trim();
        if (value.startsWith("```") && value.endsWith("```")) {
            int firstLineEnd = value.indexOf('\n');
            if (firstLineEnd >= 0) {
                return value.substring(firstLineEnd + 1, value.length() - 3).trim();
            }
        }
        return value;
    }

    private BusinessException invalid() {
        return new BusinessException(422, "模型结构化意图必须包含 tool 和对象类型 input");
    }
}
