package com.asset.service.impl;

import com.asset.ai.runtime.AiRunEventPublisher;
import com.asset.ai.runtime.AiRunStateManager;
import com.asset.security.LoginUser;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@RequiredArgsConstructor
public class AiRunDispatcher {
    private final AiRunExecutor runExecutor;
    private final AiRunStateManager runStateManager;
    private final AiRunEventPublisher eventPublisher;

    public void dispatchAfterCommit(Long runId, LoginUser user, String userMessage) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
            || !TransactionSynchronizationManager.isSynchronizationActive()) {
            dispatch(runId, user, userMessage);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                dispatch(runId, user, userMessage);
            }
        });
    }

    private void dispatch(Long runId, LoginUser user, String userMessage) {
        try {
            runExecutor.execute(runId, user, userMessage);
        } catch (TaskRejectedException ex) {
            String message = "AI 运行队列已满，请稍后重试";
            if (runStateManager.markFailed(runId, "AI_RUN_QUEUE_FULL", message, 0L)) {
                eventPublisher.publish(runId, "run.failed", Map.of("message", message));
            }
        }
    }
}
