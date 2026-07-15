package com.asset.ai.tool;

import com.asset.ai.runtime.AiMetrics;
import com.asset.ai.security.AiDataSanitizer;
import com.asset.common.BusinessException;
import com.asset.config.AiProperties;
import com.asset.entity.ai.AiToolCall;
import com.asset.mapper.ai.AiToolCallMapper;
import com.asset.util.SecurityUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiToolRegistry {
    private final List<AiTool> tools;
    private final AiToolCallMapper toolCallMapper;
    private final ObjectMapper objectMapper;
    private final AiDataSanitizer sanitizer;
    private final AiProperties properties;
    private final AiMetrics metrics;

    public List<Map<String, Object>> definitions() {
        return tools.stream()
            .filter(AiTool::modelVisible)
            .map(tool -> definition(tool.metadata()))
            .toList();
    }

    public Set<String> modelToolNames() {
        return tools.stream()
            .filter(AiTool::modelVisible)
            .map(AiTool::name)
            .collect(Collectors.toUnmodifiableSet());
    }

    public AiToolResult executeModelTool(Long runId, String name, Map<String, Object> input) {
        AiTool tool = toolMap().get(name);
        if (tool == null) throw new BusinessException(404, "AI Tool 不存在");
        if (!tool.modelVisible()) {
            throw new BusinessException(403, "该 Tool 不对模型开放");
        }
        if (!hasAuthority(tool.requiredAuthority())) throw new BusinessException(403, "无权调用该 Tool");
        if (!hasAllowedRole(tool.metadata().allowedRoles())) throw new BusinessException(403, "当前角色不允许调用该 Tool");
        requireAvailableCall(runId);
        AiToolCall call = new AiToolCall();
        call.setRunId(runId);
        call.setToolName(tool.name());
        call.setRiskLevel(tool.riskLevel().name());
        call.setInputSummary(summary(input));
        call.setStatus("RUNNING");
        toolCallMapper.insert(call);
        long start = System.currentTimeMillis();
        try {
            Object output = tool.execute(input == null ? Map.of() : input);
            call.setStatus("SUCCEEDED");
            call.setOutputSummary(summary(output));
            return new AiToolResult(tool.name(), tool.riskLevel(), output);
        } catch (RuntimeException ex) {
            call.setStatus("FAILED");
            call.setErrorMessage(limit(sanitizer.sanitizeText(ex.getMessage()), 500));
            throw ex;
        } finally {
            long durationMs = System.currentTimeMillis() - start;
            call.setDurationMs(durationMs);
            toolCallMapper.updateById(call);
            metrics.recordToolCall(tool.name(), call.getStatus(), durationMs);
        }
    }

    private Map<String, Object> definition(AiToolMetadata metadata) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("name", metadata.name());
        value.put("description", metadata.description());
        value.put("inputSchema", metadata.inputSchema());
        value.put("outputSchema", metadata.outputSchema());
        value.put("requiredAuthority", metadata.requiredAuthority());
        value.put("riskLevel", metadata.riskLevel().name());
        value.put("sideEffect", metadata.sideEffect().name());
        value.put("confirmationRequired", metadata.confirmationRequired());
        value.put("timeoutSeconds", metadata.timeoutSeconds());
        value.put("idempotencyPolicy", metadata.idempotencyPolicy().name());
        value.put("allowedRoles", metadata.allowedRoles());
        value.put("modelVisible", metadata.modelVisible());
        return value;
    }

    private void requireAvailableCall(Long runId) {
        if (runId == null) throw new BusinessException(400, "AI Tool 调用缺少运行标识");
        long calls = toolCallMapper.selectCount(new LambdaQueryWrapper<AiToolCall>()
            .eq(AiToolCall::getRunId, runId));
        if (calls >= Math.max(1, properties.getMaxToolCalls())) {
            throw new BusinessException(429, "AI Tool 调用次数已达到上限");
        }
    }

    private Map<String, AiTool> toolMap() {
        return tools.stream().collect(Collectors.toMap(AiTool::name, Function.identity()));
    }

    private boolean hasAuthority(String authority) {
        if (authority == null || authority.isBlank()) return true;
        return SecurityUtils.currentLoginUser().getAuthorities().stream().anyMatch(value -> authority.equals(value.getAuthority()));
    }

    private boolean hasAllowedRole(Set<String> allowedRoles) {
        if (allowedRoles == null || allowedRoles.isEmpty()) return true;
        return SecurityUtils.currentLoginUser().getAuthorities().stream()
            .anyMatch(value -> allowedRoles.contains(value.getAuthority()));
    }

    private String summary(Object value) {
        try { return limit(sanitizer.sanitizeText(objectMapper.writeValueAsString(value)), 2000); }
        catch (Exception ex) { return limit(String.valueOf(value), 2000); }
    }

    private String limit(String value, int max) {
        if (value == null || value.length() <= max) return value;
        return value.substring(0, max);
    }
}
