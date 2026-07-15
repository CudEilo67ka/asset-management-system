package com.asset.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.asset.entity.ai.AiPlan;
import com.asset.mapper.ai.AiPlanMapper;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiPlanTransactionServiceTest {
    @Mock private AiPlanMapper planMapper;
    @Mock private AssetApplyService applyService;
    @Mock private AssetService assetService;

    private AiPlanTransactionService service;

    @BeforeEach
    void setUp() {
        service = new AiPlanTransactionService(planMapper, applyService, assetService, new ObjectMapper());
    }

    @Test
    void should_persistExpiredStatus_when_planTimeHasElapsed() {
        AiPlan plan = plan("WAITING_CONFIRMATION");
        plan.setExpireTime(LocalDateTime.now().minusMinutes(1));
        when(planMapper.selectById(1L)).thenReturn(plan);
        when(planMapper.updateById(plan)).thenReturn(1);

        var result = service.confirm(1L, 99L);

        assertThat(result.conflictMessage()).isEqualTo("计划已过期");
        assertThat(result.plan().getStatus()).isEqualTo("EXPIRED");
        verify(planMapper).updateById(plan);
        verifyNoInteractions(applyService, assetService);
    }

    @Test
    void should_returnSucceededPlan_when_confirmationIsRepeated() {
        AiPlan plan = plan("SUCCEEDED");
        when(planMapper.selectById(1L)).thenReturn(plan);

        var result = service.confirm(1L, 99L);

        assertThat(result.conflictMessage()).isNull();
        assertThat(result.plan().getStatus()).isEqualTo("SUCCEEDED");
        verify(planMapper, never()).updateById(any(AiPlan.class));
        verifyNoInteractions(applyService, assetService);
    }

    private AiPlan plan(String status) {
        AiPlan plan = new AiPlan();
        plan.setPlanId(1L);
        plan.setUserId(99L);
        plan.setStatus(status);
        plan.setExpireTime(LocalDateTime.now().plusMinutes(30));
        plan.setVersion(0);
        return plan;
    }
}
