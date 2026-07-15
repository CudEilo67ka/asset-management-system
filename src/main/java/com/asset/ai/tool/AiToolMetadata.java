package com.asset.ai.tool;

import java.util.Map;
import java.util.Set;

public record AiToolMetadata(
    String name,
    String description,
    Map<String, Object> inputSchema,
    Map<String, Object> outputSchema,
    String requiredAuthority,
    ToolRiskLevel riskLevel,
    AiToolSideEffect sideEffect,
    boolean confirmationRequired,
    int timeoutSeconds,
    AiToolIdempotencyPolicy idempotencyPolicy,
    Set<String> allowedRoles,
    boolean modelVisible
) {
    public AiToolMetadata {
        inputSchema = inputSchema == null ? Map.of() : Map.copyOf(inputSchema);
        outputSchema = outputSchema == null ? Map.of() : Map.copyOf(outputSchema);
        allowedRoles = allowedRoles == null ? Set.of() : Set.copyOf(allowedRoles);
        if (timeoutSeconds <= 0) {
            throw new IllegalArgumentException("Tool 超时时间必须大于 0");
        }

    }
}
