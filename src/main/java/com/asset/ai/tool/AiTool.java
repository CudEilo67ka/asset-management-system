package com.asset.ai.tool;

import java.util.Map;

public interface AiTool {
    AiToolMetadata metadata();

    default String name() {
        return metadata().name();
    }

    default String description() {
        return metadata().description();
    }

    default ToolRiskLevel riskLevel() {
        return metadata().riskLevel();
    }

    default String requiredAuthority() {
        return metadata().requiredAuthority();
    }

    default boolean modelVisible() {
        return metadata().modelVisible();
    }

    Object execute(Map<String, Object> input);
}
