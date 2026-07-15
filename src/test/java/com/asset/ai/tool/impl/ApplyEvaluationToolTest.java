package com.asset.ai.tool.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.asset.ai.tool.AiEvidence;
import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetRepairService;
import com.asset.service.asset.AssetService;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.entity.asset.AssetRepair;
import com.asset.vo.asset.AssetVO;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ApplyEvaluationToolTest {
    private final AssetApplyService applyService = mock(AssetApplyService.class);
    private final AssetService assetService = mock(AssetService.class);
    private final AssetRepairService repairService = mock(AssetRepairService.class);
    private final ApplyEvaluationTool tool = new ApplyEvaluationTool(applyService, assetService, repairService);

    @Test
    void should_preferCandidateWithLessRepairHistoryAndReturnVersionSnapshot() {
        AssetApplyVO apply = pendingApply(10L, 3, 20L, 1);
        AssetVO olderButRepaired = candidate(30L, 4, LocalDate.of(2023, 1, 1));
        AssetVO newerWithoutRepair = candidate(31L, 5, LocalDate.of(2024, 1, 1));
        AssetRepair firstRepair = repair(30L, 3);
        AssetRepair secondRepair = repair(30L, 3);
        when(applyService.getApplyDetail(10L)).thenReturn(apply);
        when(assetService.pageAssets(any())).thenReturn(new PageResult<>(
            List.of(olderButRepaired, newerWithoutRepair), 2L, 1, 100));
        when(repairService.listRepairHistoryByAssetIds(List.of(30L, 31L)))
            .thenReturn(List.of(firstRepair, secondRepair));

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) tool.execute(Map.of("applyId", 10L));

        assertThat(result).containsEntry("evaluation", "DRAFT_READY")
            .containsEntry("canPrepareDraft", true)
            .containsEntry("confidence", 95)
            .containsEntry("requiresHumanAction", true);
        assertThat(result.get("recommendedAssetIds")).isEqualTo(List.of(31L));
        assertThat(result.get("recommendedAssetVersions")).isEqualTo(Map.of("31", 5));
        assertThat(result.get("evidence")).asList().allMatch(item -> item instanceof AiEvidence);
        verify(applyService, never()).approveApply(org.mockito.ArgumentMatchers.anyLong(), any());
    }

    @Test
    void should_reportInsufficientInventoryWithoutGeneratingApprovalDecision() {
        when(applyService.getApplyDetail(10L)).thenReturn(pendingApply(10L, 3, 20L, 2));
        when(assetService.pageAssets(any())).thenReturn(new PageResult<>(
            List.of(candidate(30L, 4, LocalDate.of(2023, 1, 1))), 1L, 1, 100));
        when(repairService.listRepairHistoryByAssetIds(List.of(30L))).thenReturn(List.of());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) tool.execute(Map.of("applyId", 10L));

        assertThat(result).containsEntry("evaluation", "INSUFFICIENT_INVENTORY")
            .containsEntry("canPrepareDraft", false);
        assertThat(result.get("recommendedAssetIds")).isEqualTo(List.of());
        assertThat(result.get("risks")).asList().anyMatch(item -> item.toString().contains("资产不足"));
    }

    @Test
    void should_rejectNonPendingApplyBeforeInventoryQuery() {
        AssetApplyVO apply = pendingApply(10L, 3, 20L, 1);
        apply.setStatus(2);
        when(applyService.getApplyDetail(10L)).thenReturn(apply);

        assertThatThrownBy(() -> tool.execute(Map.of("applyId", 10L)))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅待审批申领");

        verify(assetService, never()).pageAssets(any());
    }

    private AssetApplyVO pendingApply(Long id, Integer version, Long categoryId, Integer count) {
        AssetApplyVO apply = new AssetApplyVO();
        apply.setApplyId(id);
        apply.setVersion(version);
        apply.setStatus(1);
        apply.setCategoryId(categoryId);
        apply.setApplyCount(count);
        return apply;
    }

    private AssetVO candidate(Long id, Integer version, LocalDate purchaseDate) {
        AssetVO asset = new AssetVO();
        asset.setAssetId(id);
        asset.setVersion(version);
        asset.setStatus(1);
        asset.setCategoryId(20L);
        asset.setPurchaseDate(purchaseDate);
        return asset;
    }

    private AssetRepair repair(Long assetId, Integer status) {
        AssetRepair repair = new AssetRepair();
        repair.setRepairId(System.nanoTime());
        repair.setAssetId(assetId);
        repair.setStatus(status);
        return repair;
    }
}