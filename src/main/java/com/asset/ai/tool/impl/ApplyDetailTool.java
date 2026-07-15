package com.asset.ai.tool.impl;

import com.asset.ai.tool.AiTool;
import com.asset.ai.tool.AiToolIdempotencyPolicy;
import com.asset.ai.tool.AiToolMetadata;
import com.asset.ai.tool.AiToolSchemas;
import com.asset.ai.tool.AiToolSideEffect;
import com.asset.ai.tool.ToolRiskLevel;
import com.asset.common.BusinessException;
import com.asset.service.asset.AssetApplyService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ApplyDetailTool implements AiTool {
    private final AssetApplyService applyService;

    @Override
    public AiToolMetadata metadata() {
        return new AiToolMetadata(
            "apply.getDetail",
            "查询申领单详情",
            AiToolSchemas.object(Map.of(
                "applyId", AiToolSchemas.integer("申领单 ID")
            ), List.of("applyId")),
            AiToolSchemas.object(Map.of(
                "apply", AiToolSchemas.any("申领单详情")
            ), List.of()),
            "asset:apply:query",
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
        if (input.get("applyId") == null) throw new BusinessException("applyId 不能为空");
        return applyService.getApplyDetail(Long.valueOf(String.valueOf(input.get("applyId"))));
    }
}
