package com.asset.ai.runtime;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiMetrics {
    private static final String UNKNOWN = "UNKNOWN";

    private final MeterRegistry meterRegistry;

    public void recordRunFinished(String status, long durationMs, Integer inputTokens, Integer outputTokens) {
        try {
            String normalizedStatus = tag(status);
            Counter.builder("asset.ai.run.total")
                .description("AI runs reaching a terminal status")
                .tag("status", normalizedStatus)
                .register(meterRegistry)
                .increment();
            Timer.builder("asset.ai.run.duration")
                .description("AI run duration")
                .tag("status", normalizedStatus)
                .register(meterRegistry)
                .record(Duration.ofMillis(Math.max(0L, durationMs)));
            recordTokens("input", inputTokens);
            recordTokens("output", outputTokens);
        } catch (RuntimeException ex) {
            metricFailure(ex);
        }
    }

    public void recordRunFailure(String failureType) {
        try {
            Counter.builder("asset.ai.run.failure.total")
                .description("AI run failures by controlled type")
                .tag("type", tag(failureType))
                .register(meterRegistry)
                .increment();
        } catch (RuntimeException ex) {
            metricFailure(ex);
        }
    }

    public void recordToolCall(String toolName, String status, long durationMs) {
        try {
            String normalizedTool = tag(toolName);
            String normalizedStatus = tag(status);
            Counter.builder("asset.ai.tool.call.total")
                .description("AI Tool calls")
                .tag("tool", normalizedTool)
                .tag("status", normalizedStatus)
                .register(meterRegistry)
                .increment();
            Timer.builder("asset.ai.tool.call.duration")
                .description("AI Tool call duration")
                .tag("tool", normalizedTool)
                .tag("status", normalizedStatus)
                .register(meterRegistry)
                .record(Duration.ofMillis(Math.max(0L, durationMs)));
        } catch (RuntimeException ex) {
            metricFailure(ex);
        }
    }

    private void recordTokens(String type, Integer tokens) {
        if (tokens == null || tokens <= 0) return;
        Counter.builder("asset.ai.token.total")
            .description("AI model tokens reported by the provider")
            .tag("type", type)
            .register(meterRegistry)
            .increment(tokens);
    }

    private void metricFailure(RuntimeException ex) {
        log.warn("Failed to record AI metric: {}", ex.getClass().getSimpleName());
    }

    private String tag(String value) {
        if (value == null || value.isBlank()) return UNKNOWN;
        String normalized = value.trim().replaceAll("[^A-Za-z0-9_.-]", "_");
        return normalized.length() <= 80 ? normalized : normalized.substring(0, 80);
    }
}