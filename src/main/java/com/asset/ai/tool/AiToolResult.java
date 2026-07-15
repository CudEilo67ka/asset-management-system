package com.asset.ai.tool;

public record AiToolResult(String toolName, ToolRiskLevel riskLevel, Object data) {
}
