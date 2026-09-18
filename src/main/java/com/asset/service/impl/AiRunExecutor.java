package com.asset.service.impl;

import com.asset.ai.model.AiModelException;
import com.asset.ai.model.AiModelGateway;
import com.asset.ai.model.AiModelResponse;
import com.asset.ai.model.AiPromptMessage;
import com.asset.ai.runtime.AiIntentParser;
import com.asset.ai.runtime.AiRunEventPublisher;
import com.asset.ai.runtime.AiRunStateManager;
import com.asset.ai.runtime.AiStructuredIntent;
import com.asset.ai.security.AiDataSanitizer;
import com.asset.ai.tool.AiToolRegistry;
import com.asset.ai.tool.AiToolResult;
import com.asset.ai.tool.ToolRiskLevel;
import com.asset.common.BusinessException;
import com.asset.config.AiProperties;
import com.asset.entity.ai.AiMessage;
import com.asset.entity.ai.AiPlan;
import com.asset.entity.ai.AiRun;
import com.asset.mapper.ai.AiMessageMapper;
import com.asset.mapper.ai.AiPlanMapper;
import com.asset.mapper.ai.AiRunMapper;
import com.asset.security.LoginUser;
import com.asset.util.NoGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiRunExecutor {
    private final AiRunMapper runMapper;
    private final AiMessageMapper messageMapper;
    private final AiPlanMapper planMapper;
    private final AiToolRegistry toolRegistry;
    private final AiModelGateway modelGateway;
    private final AiRunEventPublisher eventPublisher;
    private final AiRunStateManager runStateManager;
    private final AiIntentParser intentParser;
    private final AiDataSanitizer sanitizer;
    private final ObjectMapper objectMapper;
    private final AiProperties properties;
    private final TaskScheduler timeoutScheduler;

    @Async("aiRunTaskExecutor")
    public void execute(Long runId, LoginUser user, String userMessage) {
        long start = System.currentTimeMillis();
        ScheduledFuture<?> timeoutTask = null;
        try {
            var securityContext = SecurityContextHolder.createEmptyContext();
            securityContext.setAuthentication(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
            SecurityContextHolder.setContext(securityContext);
            AiRun run = runMapper.selectById(runId);
            if (run == null || !runStateManager.markRunning(runId)) return;

            start = System.currentTimeMillis();
            long executionStart = start;
            Thread worker = Thread.currentThread();
            timeoutTask = timeoutScheduler.schedule(
                () -> timeout(runId, executionStart, worker),
                Instant.now().plusSeconds(Math.max(1, properties.getTimeoutSeconds())));

            eventPublisher.publish(runId, "run.started", Map.of("runId", runId, "model", modelGateway.modelName()));
            if (!running(runId)) return;

            AiIntentResolution intentResolution = resolveIntent(userMessage);
            if (!running(runId)) return;
            AiStructuredIntent intent = intentResolution.intent();
            eventPublisher.publish(runId, "intent.parsed", Map.of("tool", intent.toolName(), "input", intent.input()));
            if (!running(runId)) return;

            eventPublisher.publish(runId, "tool.started", Map.of("tool", intent.toolName(), "input", intent.input()));
            AiToolResult toolResult = toolRegistry.executeModelTool(runId, intent.toolName(), intent.input());
            if (!running(runId)) return;
            eventPublisher.publish(runId, "tool.completed", Map.of("tool", intent.toolName(), "riskLevel", toolResult.riskLevel().name()));
            if (!running(runId)) return;

            AiPlan plan = null;
            if (toolResult.riskLevel() == ToolRiskLevel.DRAFT
                && "apply.createApprovalDraft".equals(intent.toolName())) {
                plan = createPlan(run, toolResult);
                if (!running(runId)) return;
                eventPublisher.publish(runId, "plan.created", Map.of("planId", plan.getPlanId(), "planNo", plan.getPlanNo()));
            }
            String context = objectMapper.writeValueAsString(toolResult.data());
            String prompt = "用户问题：" + sanitizer.sanitizeText(userMessage) + "\n受控工具结果：" + sanitizer.sanitizeText(context)
                + "\n请使用中文解释结果，不要声称已经执行任何未确认的写操作。";
            if (!running(runId)) return;
            AiModelResponse response = modelGateway.complete(List.of(
                new AiPromptMessage("system", "你是资产管理系统助手，只能基于给定工具结果回答。"),
                new AiPromptMessage("user", prompt)));
            if (!running(runId)) return;

            AiMessage assistant = new AiMessage();
            assistant.setSessionId(run.getSessionId());
            assistant.setRunId(runId);
            assistant.setRole("assistant");
            assistant.setContent(response.content());
            assistant.setContentSummary(sanitizer.sanitizeText(limit(response.content(), 1000)));
            messageMapper.insert(assistant);
            if (!running(runId)) return;
            eventPublisher.publish(runId, "message.delta", Map.of("content", response.content()));

            Integer inputTokens = sumTokens(intentResolution.response().inputTokens(), response.inputTokens());
            Integer outputTokens = sumTokens(intentResolution.response().outputTokens(), response.outputTokens());
            if (runStateManager.markSucceeded(runId, inputTokens, outputTokens, System.currentTimeMillis() - start)) {
                eventPublisher.publish(runId, "run.completed", Map.of("runId", runId,
                    "planId", plan == null ? "" : String.valueOf(plan.getPlanId())));
            }
        } catch (Exception ex) {
            String errorCode = errorCode(ex);
            String errorMessage = sanitizer.sanitizeText(limit(ex.getMessage(), 500));
            if (errorMessage == null || errorMessage.isBlank()) errorMessage = "AI 运行失败";
            if (runStateManager.markFailed(runId, errorCode, errorMessage, System.currentTimeMillis() - start)) {
                eventPublisher.publish(runId, "run.failed", Map.of("message", errorMessage));
            }
        } finally {
            if (timeoutTask != null) timeoutTask.cancel(false);
            SecurityContextHolder.clearContext();
            Thread.interrupted();
        }
    }

    void timeout(Long runId, long start, Thread worker) {
        String message = "AI 运行超时";
        if (runStateManager.markFailed(runId, "AI_RUN_TIMEOUT", message, System.currentTimeMillis() - start)) {
            worker.interrupt();
            eventPublisher.publish(runId, "run.failed", Map.of("message", message));
        }
    }

    private AiPlan createPlan(AiRun run, AiToolResult result) throws Exception {
        Map<String, Object> data = objectMapper.convertValue(result.data(), new com.fasterxml.jackson.core.type.TypeReference<>() {});
        AiPlan plan = new AiPlan();
        plan.setPlanNo(NoGenerator.next("PLAN"));
        plan.setRunId(run.getRunId());
        plan.setUserId(run.getUserId());
        plan.setPlanType("APPLY_APPROVAL");
        plan.setRiskLevel("DRAFT");
        plan.setStatus("WAITING_CONFIRMATION");
        plan.setPlanData(objectMapper.writeValueAsString(data));
        Map<String, Object> versions = new LinkedHashMap<>();
        versions.put("applyVersion", data.get("applyVersion"));
        versions.put("assetVersions", data.get("assetVersions"));
        plan.setDataVersions(objectMapper.writeValueAsString(versions));
        plan.setIdempotencyKey(UUID.randomUUID().toString());
        plan.setExpireTime(LocalDateTime.now().plusMinutes(30));
        plan.setVersion(0);
        planMapper.insert(plan);
        return plan;
    }

    private AiIntentResolution resolveIntent(String userMessage) throws Exception {
        String definitions = objectMapper.writeValueAsString(toolRegistry.definitions());
        String prompt = "可用模型 Tool 定义：" + sanitizer.sanitizeText(definitions)
            + "\n用户消息：" + sanitizer.sanitizeText(userMessage)
            + "\n只输出 JSON 对象，格式为 {\"tool\":\"模型可见 Tool 名称\",\"input\":{}}。"
            + "\n不得输出 Markdown、解释文本，也不得请求最终业务写入、SQL 或权限绕过能力。";
        AiModelResponse response = modelGateway.complete(List.of(
            new AiPromptMessage("system", "你是资产管理系统的结构化意图解析器。只能从给定模型可见 Tool 中选择一个。"),
            new AiPromptMessage("user", prompt)));
        AiStructuredIntent intent = intentParser.parse(response.content(), toolRegistry.modelToolNames());
        return new AiIntentResolution(intent, response);
    }

    private String errorCode(Exception ex) {
        if (ex instanceof AiModelException modelException) return modelException.getFailureType();
        if (ex instanceof BusinessException business) return String.valueOf(business.getCode());
        return "AI_RUN_FAILED";
    }

    private Integer sumTokens(Integer first, Integer second) {
        if (first == null && second == null) return null;
        return (first == null ? 0 : first) + (second == null ? 0 : second);
    }

    private boolean running(Long runId) {
        return runStateManager.isRunning(runId);
    }

    private String limit(String value, int max) {
        if (value == null || value.length() <= max) return value;
        return value.substring(0, max);
    }

    private record AiIntentResolution(AiStructuredIntent intent, AiModelResponse response) {
    }
}
