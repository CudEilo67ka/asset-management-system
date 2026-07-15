package com.asset.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.asset.entity.ai.AiRun;
import com.asset.mapper.ai.AiRunMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;

class AiRunStateManagerTest {
    @Test
    void should_recordTerminalMetricsOnlyWhenConditionalUpdateWins() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), AiRun.class);
        AiRunMapper mapper = mock(AiRunMapper.class);
        when(mapper.update(isNull(), any())).thenReturn(1, 0);
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        AiRunStateManager manager = new AiRunStateManager(mapper, new AiMetrics(registry));

        assertThat(manager.markFailed(1L, "AI_MODEL_UPSTREAM_ERROR", "模型服务暂时不可用", 80L)).isTrue();
        assertThat(manager.markFailed(1L, "AI_RUN_TIMEOUT", "AI 运行超时", 100L)).isFalse();

        assertThat(registry.get("asset.ai.run.total").tag("status", "FAILED").counter().count()).isEqualTo(1D);
        assertThat(registry.get("asset.ai.run.failure.total").tag("type", "AI_MODEL_UPSTREAM_ERROR").counter().count()).isEqualTo(1D);
        assertThat(registry.find("asset.ai.run.failure.total").tag("type", "AI_RUN_TIMEOUT").counter()).isNull();
    }
}