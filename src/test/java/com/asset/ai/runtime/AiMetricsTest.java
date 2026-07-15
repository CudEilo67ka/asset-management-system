package com.asset.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class AiMetricsTest {
    @Test
    void should_recordRunToolFailureAndTokenMetrics_withLowCardinalityTags() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        AiMetrics metrics = new AiMetrics(registry);

        metrics.recordRunFinished("SUCCEEDED", 125L, 12, 7);
        metrics.recordRunFailure("AI_MODEL_RATE_LIMITED");
        metrics.recordToolCall("asset.search", "SUCCEEDED", 25L);

        assertThat(registry.get("asset.ai.run.total").tag("status", "SUCCEEDED").counter().count()).isEqualTo(1D);
        assertThat(registry.get("asset.ai.run.duration").tag("status", "SUCCEEDED").timer().totalTime(java.util.concurrent.TimeUnit.MILLISECONDS)).isEqualTo(125D);
        assertThat(registry.get("asset.ai.run.failure.total").tag("type", "AI_MODEL_RATE_LIMITED").counter().count()).isEqualTo(1D);
        assertThat(registry.get("asset.ai.token.total").tag("type", "input").counter().count()).isEqualTo(12D);
        assertThat(registry.get("asset.ai.token.total").tag("type", "output").counter().count()).isEqualTo(7D);
        assertThat(registry.get("asset.ai.tool.call.total").tag("tool", "asset.search").tag("status", "SUCCEEDED").counter().count()).isEqualTo(1D);
    }
}