package com.asset.ai.tool.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.asset.ai.tool.AiEvidence;
import com.asset.common.PageResult;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetService;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.vo.asset.AssetVO;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ApprovalDraftToolTest {
    @Test
    void should_returnServerEvidenceAndConfidenceWithApprovalDraft() {
        AssetApplyService applyService = mock(AssetApplyService.class);
        AssetService assetService = mock(AssetService.class);
        AssetApplyVO apply = new AssetApplyVO();
        apply.setApplyId(10L);
        apply.setVersion(3);
        apply.setStatus(1);
        apply.setCategoryId(20L);
        apply.setApplyCount(1);
        AssetVO asset = new AssetVO();
        asset.setAssetId(30L);
        asset.setVersion(4);
        asset.setCategoryId(20L);
        asset.setStatus(1);
        asset.setPurchaseDate(LocalDate.of(2024, 1, 1));
        when(applyService.getApplyDetail(10L)).thenReturn(apply);
        when(assetService.pageAssets(any())).thenReturn(new PageResult<>(List.of(asset), 1L, 1, 100));
        ApprovalDraftTool tool = new ApprovalDraftTool(applyService, assetService);

        Object output = tool.execute(Map.of("applyId", 10L));

        assertThat(output).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) output;
        assertThat(result).containsEntry("confidence", 95)
            .containsEntry("requiresHumanAction", true);
        assertThat(result.get("assetIds")).isEqualTo(List.of(30L));
        assertThat(result.get("evidence")).asList()
            .allMatch(item -> item instanceof AiEvidence);
        assertThat(result.get("humanActions")).asList().isNotEmpty();
    }
}
