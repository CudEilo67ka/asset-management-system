package com.asset.service.impl;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.asset.ai.runtime.AiRunEventPublisher;
import com.asset.ai.runtime.AiRunStateManager;
import com.asset.security.LoginUser;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class AiRunDispatcherTest {
    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    void should_dispatchOnlyAfterTransactionCommit_when_transactionIsActive() {
        AiRunExecutor executor = mock(AiRunExecutor.class);
        AiRunDispatcher dispatcher = new AiRunDispatcher(executor,
            mock(AiRunStateManager.class), mock(AiRunEventPublisher.class));
        LoginUser user = new LoginUser(99L, "tester", "测试用户", List.of());
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.initSynchronization();

        dispatcher.dispatchAfterCommit(1L, user, "message");

        verify(executor, never()).execute(1L, user, "message");
        for (TransactionSynchronization synchronization : TransactionSynchronizationManager.getSynchronizations()) {
            synchronization.afterCommit();
        }
        verify(executor).execute(1L, user, "message");
    }

    @Test
    void should_failRunWithControlledEvent_when_aiQueueRejectsExecution() {
        AiRunExecutor executor = mock(AiRunExecutor.class);
        AiRunStateManager stateManager = mock(AiRunStateManager.class);
        AiRunEventPublisher eventPublisher = mock(AiRunEventPublisher.class);
        AiRunDispatcher dispatcher = new AiRunDispatcher(executor, stateManager, eventPublisher);
        LoginUser user = new LoginUser(99L, "tester", "测试用户", List.of());
        doThrow(new TaskRejectedException("queue full")).when(executor).execute(1L, user, "message");
        when(stateManager.markFailed(eq(1L), eq("AI_RUN_QUEUE_FULL"), eq("AI 运行队列已满，请稍后重试"), anyLong()))
            .thenReturn(true);

        dispatcher.dispatchAfterCommit(1L, user, "message");

        verify(eventPublisher).publish(1L, "run.failed", Map.of("message", "AI 运行队列已满，请稍后重试"));
    }
}