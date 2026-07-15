package com.asset.ai.tool.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.asset.ai.tool.AiEvidence;
import com.asset.ai.tool.AiToolSideEffect;
import com.asset.ai.tool.ToolRiskLevel;
import com.asset.common.BusinessException;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetService;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.vo.asset.AssetVO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AssetAssignSimulationToolTest {
    private final AssetApplyService applyService = mock(AssetApplyService.class);
    private final AssetService assetService = mock(AssetService.class);
    private final AssetAssignSimulationTool tool = new AssetAssignSimulationTool(applyService, assetService);

    @Test
    void should_simulateAssignmentWithControlledEvidenceWithoutWritingBusinessState() {
        AssetApplyVO apply = pendingApply(10L, 3, 20L, 2);
        AssetVO first = assignableAsset(30L, 4, 20L);
        AssetVO second = assignableAsset(31L, 5, 20L);
        when(applyService.getApplyDetail(10L)).thenReturn(apply);
        when(assetService.getAssetDetail(30L)).thenReturn(first);
        when(assetService.getAssetDetail(31L)).thenReturn(second);

        Object output = tool.execute(Map.of(
            "applyId", 10L,
            "applyVersion", 3,
            "assetIds", List.of(30L, 31L),
            "assetVersions", Map.of("30", 4, "31", 5)
        ));

        assertThat(tool.metadata().riskLevel()).isEqualTo(ToolRiskLevel.SIMULATE);
        assertThat(tool.metadata().sideEffect()).isEqualTo(AiToolSideEffect.NONE);
        assertThat(output).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) output;
        assertThat(result).containsEntry("eligible", true)
            .containsEntry("simulatedApplyStatus", 2)
            .containsEntry("simulatedAssetStatus", 2)
            .containsEntry("confidence", 95)
            .containsEntry("requiresHumanAction", true);
        assertThat(result.get("assetVersions")).isEqualTo(Map.of("30", 4, "31", 5));
        assertThat(result.get("evidence")).asList().allMatch(item -> item instanceof AiEvidence);
        verify(applyService, never()).approveApply(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any());
        verify(assetService, never()).updateHolderAndStatus(
            org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void should_rejectStaleApplyVersionBeforeReadingAssets() {
        when(applyService.getApplyDetail(10L)).thenReturn(pendingApply(10L, 4, 20L, 1));

        assertThatThrownBy(() -> tool.execute(Map.of(
            "applyId", 10L,
            "applyVersion", 3,
            "assetIds", List.of(30L),
            "assetVersions", Map.of("30", 4)
        )))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("申领单版本已变化");

        verify(assetService, never()).getAssetDetail(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void should_rejectCandidateThatIsNotInStock() {
        when(applyService.getApplyDetail(10L)).thenReturn(pendingApply(10L, 3, 20L, 1));
        AssetVO asset = assignableAsset(30L, 4, 20L);
        asset.setStatus(3);
        when(assetService.getAssetDetail(30L)).thenReturn(asset);

        assertThatThrownBy(() -> tool.execute(Map.of(
            "applyId", 10L,
            "applyVersion", 3,
            "assetIds", List.of(30L),
            "assetVersions", Map.of("30", 4)
        )))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("不是在库状态");
    }

    @Test
    void should_rejectStaleAssetVersion() {
        when(applyService.getApplyDetail(10L)).thenReturn(pendingApply(10L, 3, 20L, 1));
        when(assetService.getAssetDetail(30L)).thenReturn(assignableAsset(30L, 5, 20L));

        assertThatThrownBy(() -> tool.execute(Map.of(
            "applyId", 10L,
            "applyVersion", 3,
            "assetIds", List.of(30L),
            "assetVersions", Map.of("30", 4)
        )))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("资产 30版本已变化");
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

    private AssetVO assignableAsset(Long id, Integer version, Long categoryId) {
        AssetVO asset = new AssetVO();
        asset.setAssetId(id);
        asset.setVersion(version);
        asset.setStatus(1);
        asset.setCategoryId(categoryId);
        return asset;
    }
}
