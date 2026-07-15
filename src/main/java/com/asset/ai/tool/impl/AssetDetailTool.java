package com.asset.ai.tool.impl;

import com.asset.ai.tool.AiTool;
import com.asset.ai.tool.AiToolIdempotencyPolicy;
import com.asset.ai.tool.AiToolMetadata;
import com.asset.ai.tool.AiToolSchemas;
import com.asset.ai.tool.AiToolSideEffect;
import com.asset.ai.tool.ToolRiskLevel;
import com.asset.common.BusinessException;
import com.asset.service.asset.AssetService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AssetDetailTool implements AiTool {
    private final AssetService assetService;

    @Override
    public AiToolMetadata metadata() {
        return new AiToolMetadata(
            "asset.getDetail",
            "查询指定资产详情",
            AiToolSchemas.object(Map.of(
                "assetId", AiToolSchemas.integer("资产 ID")
            ), List.of("assetId")),
            AiToolSchemas.object(Map.of(
                "asset", AiToolSchemas.any("资产详情")
            ), List.of()),
            "asset:asset:query",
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
        Object id = input.get("assetId");
        if (id == null) throw new BusinessException("assetId 不能为空");
        return assetService.getAssetDetail(Long.valueOf(String.valueOf(id)));
    }
}
