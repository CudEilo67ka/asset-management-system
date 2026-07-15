package com.asset.ai.tool;

import org.springframework.util.StringUtils;

public record AiEvidence(
    String type,
    String sourceObjectType,
    String sourceObjectId,
    String ruleCode,
    String summary,
    String conclusion
) {
    public AiEvidence {
        requireText(type, "证据类型不能为空");
        requireText(sourceObjectType, "证据来源对象类型不能为空");
        requireText(sourceObjectId, "证据来源对象标识不能为空");
        requireText(ruleCode, "证据规则编码不能为空");
        requireText(summary, "证据摘要不能为空");
        requireText(conclusion, "证据支持结论不能为空");
    }

    private static void requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
    }
}
