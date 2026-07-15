package com.asset.ai.tool;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AiToolSchemas {
    private AiToolSchemas() {
    }

    public static Map<String, Object> object(Map<String, Object> properties, List<String> required) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties == null ? Map.of() : properties);
        schema.put("required", required == null ? List.of() : required);
        schema.put("additionalProperties", false);
        return Map.copyOf(schema);
    }

    public static Map<String, Object> string(String description) {
        return property("string", description);
    }

    public static Map<String, Object> integer(String description) {
        return property("integer", description);
    }

    public static Map<String, Object> boundedInteger(String description, int minimum, int maximum) {
        Map<String, Object> schema = new LinkedHashMap<>(integer(description));
        schema.put("minimum", minimum);
        schema.put("maximum", maximum);
        return Map.copyOf(schema);
    }

    public static Map<String, Object> bool(String description) {
        return property("boolean", description);
    }

    public static Map<String, Object> array(String description) {
        return property("array", description);
    }

    public static Map<String, Object> array(String description, Map<String, Object> itemSchema) {
        Map<String, Object> schema = new LinkedHashMap<>(array(description));
        schema.put("items", itemSchema == null ? Map.of() : itemSchema);
        return Map.copyOf(schema);
    }

    public static Map<String, Object> any(String description) {
        return Map.of("description", description);
    }

    public static Map<String, Object> decisionSupportProperties() {
        Map<String, Object> evidenceProperties = new LinkedHashMap<>();
        evidenceProperties.put("type", string("证据类型"));
        evidenceProperties.put("sourceObjectType", string("来源业务对象类型"));
        evidenceProperties.put("sourceObjectId", string("来源业务对象标识"));
        evidenceProperties.put("ruleCode", string("服务端字段或规则编码"));
        evidenceProperties.put("summary", string("已脱敏的证据摘要"));
        evidenceProperties.put("conclusion", string("该证据支持的结论"));
        Map<String, Object> evidenceSchema = object(evidenceProperties,
            List.of("type", "sourceObjectType", "sourceObjectId", "ruleCode", "summary", "conclusion"));

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("evidence", array("服务端规则生成的结构化证据列表", evidenceSchema));
        properties.put("confidence", boundedInteger("服务端规则生成或校验的置信度", 0, 100));
        properties.put("risks", array("服务端识别的风险列表", string("风险说明")));
        properties.put("warnings", array("服务端识别的警告列表", string("警告说明")));
        properties.put("requiresHumanAction", bool("是否必须由人工确认或处理"));
        properties.put("humanActions", array("人工确认或处理要求", string("人工操作说明")));
        return Map.copyOf(properties);
    }

    private static Map<String, Object> property(String type, String description) {
        return Map.of("type", type, "description", description);
    }
}