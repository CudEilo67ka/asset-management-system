package com.asset.ai.tool.impl;

import com.asset.ai.tool.AiTool;
import com.asset.ai.tool.AiToolIdempotencyPolicy;
import com.asset.ai.tool.AiToolMetadata;
import com.asset.ai.tool.AiToolSchemas;
import com.asset.ai.tool.AiToolSideEffect;
import com.asset.ai.tool.ToolRiskLevel;
import com.asset.dto.asset.AssetQueryDTO;
import com.asset.service.asset.AssetService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AssignableAssetTool implements AiTool {
    private final AssetService assetService;

    @Override
    public AiToolMetadata metadata() {
        return new AiToolMetadata(
            "asset.findAssignable",
            "查询指定分类的可分配在库资产",
            AiToolSchemas.object(Map.of(
                "categoryId", AiToolSchemas.integer("资产分类 ID")
            ), List.of()),
            AiToolSchemas.object(Map.of(
                "records", AiToolSchemas.array("可分配资产列表"),
                "total", AiToolSchemas.integer("可分配资产数量")
            ), List.of("records")),
            "asset:asset:list",
            ToolRiskLevel.ANALYZE,
            AiToolSideEffect.NONE,
            false,
            5,
            AiToolIdempotencyPolicy.READ_ONLY,
            java.util.Set.of(),
            true
        );
    }

    public Object execute(Map<String, Object> input) {
        AssetQueryDTO query = new AssetQueryDTO();
        if (input.get("categoryId") != null) query.setCategoryId(Long.valueOf(String.valueOf(input.get("categoryId"))));
        query.setStatus(1);
        query.setPage(1);
        query.setPageSize(100);
        return assetService.pageAssets(query);
    }
}
