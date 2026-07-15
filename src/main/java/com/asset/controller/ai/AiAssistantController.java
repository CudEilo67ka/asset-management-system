package com.asset.controller.ai;

import com.asset.ai.tool.AiToolRegistry;
import com.asset.common.Result;
import com.asset.dto.ai.AiMessageCreateDTO;
import com.asset.dto.ai.AiSessionCreateDTO;
import com.asset.entity.ai.AiRunEvent;
import com.asset.service.ai.AiAssistantService;
import com.asset.vo.ai.AiMessageVO;
import com.asset.vo.ai.AiPlanVO;
import com.asset.vo.ai.AiRunCreatedVO;
import com.asset.vo.ai.AiRunVO;
import com.asset.vo.ai.AiSessionVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
public class AiAssistantController {
    private final AiAssistantService assistantService;
    private final AiToolRegistry toolRegistry;

    @Operation(summary = "创建 AI 会话")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @PostMapping("/sessions")
    public Result<AiSessionVO> createSession(@Valid @RequestBody(required = false) AiSessionCreateDTO body) {
        return Result.ok(assistantService.createSession(body));
    }

    @Operation(summary = "查询 AI 会话")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @GetMapping("/sessions/{id}")
    public Result<AiSessionVO> session(@PathVariable Long id) {
        return Result.ok(assistantService.getSession(id));
    }

    @Operation(summary = "查询会话消息")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @GetMapping("/sessions/{id}/messages")
    public Result<List<AiMessageVO>> messages(@PathVariable Long id) {
        return Result.ok(assistantService.messages(id));
    }

    @Operation(summary = "提交 AI 消息")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @PostMapping("/sessions/{id}/messages")
    public Result<AiRunCreatedVO> send(@PathVariable Long id, @Valid @RequestBody AiMessageCreateDTO body) {
        return Result.ok(assistantService.sendMessage(id, body));
    }

    @Operation(summary = "查询 AI 运行")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @GetMapping("/runs/{id}")
    public Result<AiRunVO> run(@PathVariable Long id) {
        return Result.ok(assistantService.getRun(id));
    }

    @Operation(summary = "订阅 AI 运行事件")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @GetMapping(value = "/runs/{id}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(@PathVariable Long id) {
        return assistantService.stream(id);
    }

    @Operation(summary = "查询 AI 运行事件记录")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @GetMapping("/runs/{id}/event-records")
    public Result<List<AiRunEvent>> eventRecords(@PathVariable Long id) {
        return Result.ok(assistantService.events(id));
    }

    @Operation(summary = "取消 AI 运行")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @PostMapping("/runs/{id}/cancel")
    public Result<Void> cancelRun(@PathVariable Long id) {
        assistantService.cancelRun(id);
        return Result.ok();
    }

    @Operation(summary = "查询 AI 计划")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @GetMapping("/plans/{id}")
    public Result<AiPlanVO> plan(@PathVariable Long id) {
        return Result.ok(assistantService.getPlan(id));
    }

    @Operation(summary = "确认 AI 计划")
    @PreAuthorize("hasAuthority('ai:plan:execute')")
    @PostMapping("/plans/{id}/confirm")
    public Result<AiPlanVO> confirmPlan(@PathVariable Long id) {
        return Result.ok(assistantService.confirmPlan(id));
    }

    @Operation(summary = "取消 AI 计划")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @PostMapping("/plans/{id}/cancel")
    public Result<AiPlanVO> cancelPlan(@PathVariable Long id) {
        return Result.ok(assistantService.cancelPlan(id));
    }

    @Operation(summary = "查询可用 AI Tool")
    @PreAuthorize("hasAuthority('ai:assistant:use')")
    @GetMapping("/tools")
    public Result<List<Map<String, Object>>> tools() {
        return Result.ok(toolRegistry.definitions());
    }
}
