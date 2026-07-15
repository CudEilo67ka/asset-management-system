package com.asset.ai.runtime;

import com.asset.entity.ai.AiRun;
import com.asset.mapper.ai.AiRunMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiRunStateManager {
    private static final List<String> ACTIVE_STATUSES = List.of("QUEUED", "RUNNING");

    private final AiRunMapper runMapper;
    private final AiMetrics metrics;

    public boolean markRunning(Long runId) {
        return runMapper.update(null, new LambdaUpdateWrapper<AiRun>()
            .eq(AiRun::getRunId, runId)
            .eq(AiRun::getStatus, "QUEUED")
            .set(AiRun::getStatus, "RUNNING")
            .set(AiRun::getStartedTime, LocalDateTime.now())) == 1;
    }

    public boolean markSucceeded(Long runId, Integer inputTokens, Integer outputTokens, long durationMs) {
        boolean updated = runMapper.update(null, new LambdaUpdateWrapper<AiRun>()
            .eq(AiRun::getRunId, runId)
            .eq(AiRun::getStatus, "RUNNING")
            .set(AiRun::getStatus, "SUCCEEDED")
            .set(AiRun::getInputTokens, inputTokens)
            .set(AiRun::getOutputTokens, outputTokens)
            .set(AiRun::getDurationMs, durationMs)
            .set(AiRun::getFinishedTime, LocalDateTime.now())) == 1;
        if (updated) metrics.recordRunFinished("SUCCEEDED", durationMs, inputTokens, outputTokens);
        return updated;
    }

    public boolean markFailed(Long runId, String errorCode, String errorMessage, long durationMs) {
        boolean updated = runMapper.update(null, new LambdaUpdateWrapper<AiRun>()
            .eq(AiRun::getRunId, runId)
            .in(AiRun::getStatus, ACTIVE_STATUSES)
            .set(AiRun::getStatus, "FAILED")
            .set(AiRun::getErrorCode, errorCode)
            .set(AiRun::getErrorMessage, errorMessage)
            .set(AiRun::getDurationMs, durationMs)
            .set(AiRun::getFinishedTime, LocalDateTime.now())) == 1;
        if (updated) {
            metrics.recordRunFinished("FAILED", durationMs, null, null);
            metrics.recordRunFailure(errorCode);
        }
        return updated;
    }

    public boolean markCancelled(Long runId) {
        AiRun run = runMapper.selectById(runId);
        long durationMs = elapsed(run);
        boolean updated = runMapper.update(null, new LambdaUpdateWrapper<AiRun>()
            .eq(AiRun::getRunId, runId)
            .in(AiRun::getStatus, ACTIVE_STATUSES)
            .set(AiRun::getStatus, "CANCELLED")
            .set(AiRun::getDurationMs, durationMs)
            .set(AiRun::getFinishedTime, LocalDateTime.now())) == 1;
        if (updated) metrics.recordRunFinished("CANCELLED", durationMs, null, null);
        return updated;
    }

    public boolean isRunning(Long runId) {
        AiRun run = runMapper.selectById(runId);
        return run != null && "RUNNING".equals(run.getStatus());
    }

    private long elapsed(AiRun run) {
        if (run == null) return 0L;
        LocalDateTime start = run.getStartedTime() != null ? run.getStartedTime() : run.getCreateTime();
        return start == null ? 0L : Math.max(0L, Duration.between(start, LocalDateTime.now()).toMillis());
    }
}