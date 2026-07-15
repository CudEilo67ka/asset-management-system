package com.asset.ai.tool.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.asset.ai.security.AiDataSanitizer;
import com.asset.ai.tool.AiEvidence;
import com.asset.ai.tool.AiToolSideEffect;
import com.asset.ai.tool.ToolRiskLevel;
import com.asset.common.BusinessException;
import com.asset.service.asset.AssetImportService;
import com.asset.vo.asset.AssetImportPreviewVO;
import com.asset.vo.asset.AssetImportRowVO;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ImportCreatePreviewToolTest {
    private final AssetImportService importService = mock(AssetImportService.class);
    private final ImportCreatePreviewTool tool = new ImportCreatePreviewTool(importService, new AiDataSanitizer());

    @Test
    void should_createOrdinaryPreviewDraftUsingOnlySelectedColumnMappings() {
        AssetImportPreviewVO preview = new AssetImportPreviewVO();
        preview.setBatchId(100L);
        preview.setBatchNo("IMP-AI-100");
        preview.setStatus("PREVIEW_READY");
        preview.setTotalRows(1);
        preview.setValidRows(1);
        preview.setErrorRows(0);
        preview.setExpireTime(LocalDateTime.of(2026, 7, 22, 12, 0));
        preview.setRows(List.of(new AssetImportRowVO(2, "VALID",
            Map.of("assetName", "开发笔记本", "categoryCode", "ELECTRONIC"), List.of())));
        when(importService.createPreviewDraft(eq("source.xlsx"), anyList())).thenReturn(preview);

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) tool.execute(Map.of(
            "fileName", "source.xlsx",
            "headers", List.of("设备名称", "设备分类", "无关说明"),
            "rows", List.of(Map.of("设备名称", "开发笔记本", "设备分类", "ELECTRONIC", "无关说明", "Bearer secret-token")),
            "columnMapping", Map.of("设备名称", "assetName", "设备分类", "categoryCode")
        ));

        assertThat(tool.metadata().riskLevel()).isEqualTo(ToolRiskLevel.DRAFT);
        assertThat(tool.metadata().sideEffect()).isEqualTo(AiToolSideEffect.PLAN_ONLY);
        assertThat(result).containsEntry("batchId", 100L)
            .containsEntry("status", "PREVIEW_READY")
            .containsEntry("confidence", 95)
            .containsEntry("requiresHumanAction", true);
        assertThat(result.get("evidence")).asList().allMatch(item -> item instanceof AiEvidence);
        ArgumentCaptor<List<Map<String, Object>>> rows = ArgumentCaptor.forClass(List.class);
        verify(importService).createPreviewDraft(eq("source.xlsx"), rows.capture());
        assertThat(rows.getValue()).singleElement().satisfies(row -> {
            assertThat(row).containsOnlyKeys("assetName", "categoryCode");
            assertThat(row).containsEntry("assetName", "开发笔记本")
                .containsEntry("categoryCode", "ELECTRONIC");
        });
        verify(importService, never()).confirm(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void should_rejectMappingWithoutRequiredCategoryBeforeCreatingBatch() {
        assertThatThrownBy(() -> tool.execute(Map.of(
            "fileName", "source.xlsx",
            "headers", List.of("设备名称"),
            "rows", List.of(Map.of("设备名称", "开发笔记本")),
            "columnMapping", Map.of("设备名称", "assetName")
        )))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("categoryCode");

        verifyNoInteractions(importService);
    }
}