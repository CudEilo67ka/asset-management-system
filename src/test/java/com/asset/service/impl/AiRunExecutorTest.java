package com.asset.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.asset.ai.model.AiModelGateway;
import com.asset.ai.runtime.AiIntentParser;
import com.asset.ai.runtime.AiRunEventPublisher;
import com.asset.ai.runtime.AiRunStateManager;
import com.asset.ai.security.AiDataSanitizer;
import com.asset.ai.tool.AiToolRegistry;
import com.asset.config.AiProperties;
import com.asset.mapper.ai.AiMessageMapper;
import com.asset.mapper.ai.AiPlanMapper;
import com.asset.mapper.ai.AiRunMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.TaskScheduler;

class AiRunExecutorTest {
    @Test
    void should_interruptWorkerAndPublishFailure_when_timeoutWinsTerminalState() {
        AiRunStateManager stateManager = mock(AiRunStateManager.class);
        AiRunEventPublisher eventPublisher = mock(AiRunEventPublisher.class);
        when(stateManager.markFailed(eq(1L), eq("AI_RUN_TIMEOUT"), eq("AI 运行超时"), anyLong())).thenReturn(true);
        AiRunExecutor executor = new AiRunExecutor(
            mock(AiRunMapper.class), mock(AiMessageMapper.class), mock(AiPlanMapper.class),
            mock(AiToolRegistry.class), mock(AiModelGateway.class), eventPublisher, stateManager,
            mock(AiIntentParser.class), new AiDataSanitizer(), new ObjectMapper(), new AiProperties(),
            mock(TaskScheduler.class));
        Thread worker = new Thread();

        executor.timeout(1L, System.currentTimeMillis() - 20L, worker);

        assertThat(worker.isInterrupted()).isTrue();
        verify(eventPublisher).publish(1L, "run.failed", Map.of("message", "AI 运行超时"));
    }
}