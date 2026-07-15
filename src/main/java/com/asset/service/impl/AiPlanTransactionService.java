package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.dto.asset.AssetApplyApproveDTO;
import com.asset.entity.ai.AiPlan;
import com.asset.mapper.ai.AiPlanMapper;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetService;
import com.asset.vo.ai.AiPlanVO;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.vo.asset.AssetVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AiPlanTransactionService {
    private final AiPlanMapper planMapper;
    private final AssetApplyService applyService;
    private final AssetService assetService;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public ConfirmationResult confirm(Long planId, Long userId) {
        AiPlan plan = ownedPlan(planId, userId);
        if ("SUCCEEDED".equals(plan.getStatus())) {
            return ConfirmationResult.succeeded(planVO(plan));
        }
        if (!"WAITING_CONFIRMATION".equals(plan.getStatus())) {
            throw new BusinessException(409, "计划当前状态不可确认");
        }
        if (!plan.getExpireTime().isAfter(LocalDateTime.now())) {
            return expire(plan, "计划已过期");
        }

        Map<String, Object> data = readMap(plan.getPlanData());
        Long applyId = Long.valueOf(String.valueOf(data.get("applyId")));
        AssetApplyVO apply = applyService.getApplyDetail(applyId);
        if (!Objects.equals(apply.getVersion(), intValue(data.get("applyVersion")))) {
            return expire(plan, "业务数据已变化，计划已过期");
        }
        List<Long> assetIds = objectMapper.convertValue(data.get("assetIds"), new TypeReference<>() {});
        Map<String, Integer> versions = objectMapper.convertValue(data.get("assetVersions"), new TypeReference<>() {});
        for (Long assetId : assetIds) {
            AssetVO asset = assetService.getAssetDetail(assetId);
            if (!Objects.equals(asset.getVersion(), versions.get(String.valueOf(assetId))) || asset.getStatus() != 1) {
                return expire(plan, "业务数据已变化，计划已过期");
            }
        }

        plan.setStatus("EXECUTING");
        if (planMapper.updateById(plan) == 0) {
            throw new BusinessException(409, "计划状态已变化");
        }
        AssetApplyApproveDTO approve = new AssetApplyApproveDTO();
        approve.setStatus(2);
        approve.setAssetIds(assetIds);
        approve.setApproveComment("AI 审批草稿经人工确认执行");
        applyService.approveApply(applyId, approve);

        plan.setStatus("SUCCEEDED");
        plan.setExecutedTime(LocalDateTime.now());
        if (planMapper.updateById(plan) == 0) {
            throw new BusinessException(409, "计划状态已变化");
        }
        return ConfirmationResult.succeeded(planVO(plan));
    }

    private AiPlan ownedPlan(Long planId, Long userId) {
        AiPlan plan = planMapper.selectById(planId);
        if (plan == null) throw new BusinessException(404, "AI 计划不存在");
        if (!userId.equals(plan.getUserId())) throw new BusinessException(403, "无权访问该计划");
        return plan;
    }

    private ConfirmationResult expire(AiPlan plan, String message) {
        plan.setStatus("EXPIRED");
        if (planMapper.updateById(plan) == 0) {
            throw new BusinessException(409, "计划状态已变化");
        }
        return ConfirmationResult.conflict(planVO(plan), message);
    }

    private Map<String, Object> readMap(String value) {
        try {
            return objectMapper.readValue(value, new TypeReference<>() {});
        } catch (Exception ex) {
            throw new BusinessException(500, "计划数据解析失败");
        }
    }

    private Integer intValue(Object value) {
        return value == null ? null : Integer.valueOf(String.valueOf(value));
    }

    private AiPlanVO planVO(AiPlan value) {
        AiPlanVO vo = new AiPlanVO();
        BeanUtils.copyProperties(value, vo);
        return vo;
    }

    public record ConfirmationResult(AiPlanVO plan, String conflictMessage) {
        public static ConfirmationResult succeeded(AiPlanVO plan) {
            return new ConfirmationResult(plan, null);
        }

        public static ConfirmationResult conflict(AiPlanVO plan, String message) {
            return new ConfirmationResult(plan, message);
        }
    }
}
