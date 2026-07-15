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
public class AssetSearchTool implements AiTool {
    private final AssetService assetService;

    @Override
    public AiToolMetadata metadata() {
        return new AiToolMetadata(
            "asset.search",
            "按关键词、分类和状态查询资产",
            AiToolSchemas.object(Map.of(
                "keyword", AiToolSchemas.string("资产名称、编码或备注关键词"),
                "categoryId", AiToolSchemas.integer("资产分类 ID"),
                "status", AiToolSchemas.integer("资产状态"),
                "pageSize", AiToolSchemas.integer("返回条数，最大 100")
            ), List.of()),
            AiToolSchemas.object(Map.of(
                "records", AiToolSchemas.array("资产列表"),
                "total", AiToolSchemas.integer("命中总数"),
                "page", AiToolSchemas.integer("页码"),
                "pageSize", AiToolSchemas.integer("每页条数")
            ), List.of("records", "total")),
            "asset:asset:list",
            ToolRiskLevel.READ,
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
        query.setKeyword(text(input.get("keyword")));
        query.setCategoryId(longValue(input.get("categoryId")));
        query.setStatus(intValue(input.get("status")));
        query.setPage(1);
        query.setPageSize(Math.min(intValue(input.getOrDefault("pageSize", 20)) == null ? 20 : intValue(input.get("pageSize")), 100));
        return assetService.pageAssets(query);
    }
    private String text(Object value) { return value == null ? null : String.valueOf(value); }
    private Long longValue(Object value) { return value == null ? null : Long.valueOf(String.valueOf(value)); }
    private Integer intValue(Object value) { return value == null ? null : Integer.valueOf(String.valueOf(value)); }
}
