package com.asset.ai.tool.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.asset.ai.security.AiDataSanitizer;
import com.asset.ai.tool.AiEvidence;
import com.asset.entity.asset.AssetCategory;
import com.asset.service.asset.AssetCategoryService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ImportAnalyzeToolTest {
    private final AssetCategoryService categoryService = mock(AssetCategoryService.class);
    private final ImportAnalyzeTool tool = new ImportAnalyzeTool(categoryService, new AiDataSanitizer());

    @Test
    void should_suggestColumnAndCategoryMappingsWithoutChangingSourceRows() {
        when(categoryService.list()).thenReturn(List.of(category(1L, "电子设备", "ELECTRONIC")));
        Map<String, Object> sourceRow = Map.of(
            "设备名称", "开发笔记本",
            "设备分类", "电子设",
            "采购价格", "not-a-number",
            "采购日期", "2026-07-01"
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) tool.execute(Map.of(
            "headers", List.of("设备名称", "设备分类", "采购价格", "采购日期", "忽略列"),
            "sampleRows", List.of(sourceRow)
        ));

        assertThat(result).containsEntry("mappingStatus", "READY")
            .containsEntry("sampleIssueCount", 1)
            .containsEntry("confidence", 75)
            .containsEntry("requiresHumanAction", true);
        assertThat(result.get("columnMappings")).asList().anyMatch(item -> item.toString().contains("assetName"));
        assertThat(result.get("categorySuggestions")).asList().singleElement()
            .satisfies(item -> assertThat(item.toString()).contains("ELECTRONIC"));
        assertThat(result.get("sampleIssues")).asList().singleElement()
            .satisfies(item -> assertThat(item.toString()).contains("DECIMAL_FORMAT"));
        assertThat(result.get("evidence")).asList().allMatch(item -> item instanceof AiEvidence);
        assertThat(sourceRow).containsEntry("设备分类", "电子设");
    }

    @Test
    void should_requireHumanReviewWhenRequiredColumnCannotBeMapped() {
        when(categoryService.list()).thenReturn(List.of());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) tool.execute(Map.of(
            "headers", List.of("设备名称", "未知分类字段"),
            "sampleRows", List.of()
        ));

        assertThat(result).containsEntry("mappingStatus", "NEEDS_REVIEW")
            .containsEntry("confidence", 45);
        assertThat(result.get("missingRequiredFields")).isEqualTo(List.of("categoryCode"));
        assertThat(result.get("risks")).asList().anyMatch(item -> item.toString().contains("必填字段"));
    }

    private AssetCategory category(Long id, String name, String code) {
        AssetCategory category = new AssetCategory();
        category.setCategoryId(id);
        category.setCategoryName(name);
        category.setCategoryCode(code);
        category.setStatus(1);
        return category;
    }
}