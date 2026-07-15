package com.asset.ai.tool.impl;

import com.asset.ai.tool.AiDecisionSupport;
import com.asset.ai.tool.AiEvidence;
import com.asset.ai.tool.AiTool;
import com.asset.ai.tool.AiToolIdempotencyPolicy;
import com.asset.ai.tool.AiToolMetadata;
import com.asset.ai.tool.AiToolSchemas;
import com.asset.ai.tool.AiToolSideEffect;
import com.asset.ai.tool.ToolRiskLevel;
import com.asset.common.BusinessException;
import com.asset.dto.asset.AssetQueryDTO;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetService;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.vo.asset.AssetVO;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ApprovalDraftTool implements AiTool {
    private final AssetApplyService applyService;
    private final AssetService assetService;

    @Override
    public AiToolMetadata metadata() {
        Map<String, Object> outputProperties = new LinkedHashMap<>();
        outputProperties.put("applyId", AiToolSchemas.integer("申领单 ID"));
        outputProperties.put("applyVersion", AiToolSchemas.integer("申领单版本"));
        outputProperties.put("applyCount", AiToolSchemas.integer("申领数量"));
        outputProperties.put("assetIds", AiToolSchemas.array("建议分配资产 ID 列表"));
        outputProperties.put("assetVersions", AiToolSchemas.any("建议资产版本快照"));
        outputProperties.put("reason", AiToolSchemas.string("服务端规则解释"));
        outputProperties.putAll(AiToolSchemas.decisionSupportProperties());
        return new AiToolMetadata(
            "apply.createApprovalDraft",
            "根据申领单和库存生成待确认审批草稿",
            AiToolSchemas.object(Map.of(
                "applyId", AiToolSchemas.integer("申领单 ID")
            ), List.of("applyId")),
            AiToolSchemas.object(outputProperties,
                List.of("applyId", "assetIds", "assetVersions", "evidence", "confidence", "requiresHumanAction")),
            "asset:apply:approve",
            ToolRiskLevel.DRAFT,
            AiToolSideEffect.PLAN_ONLY,
            true,
            10,
            AiToolIdempotencyPolicy.RUN_SCOPED_DRAFT,
            java.util.Set.of(),
            true
        );
    }

    public Object execute(Map<String, Object> input) {
        if (input.get("applyId") == null) throw new BusinessException("applyId 不能为空");
        AssetApplyVO apply = applyService.getApplyDetail(Long.valueOf(String.valueOf(input.get("applyId"))));
        if (apply.getStatus() != 1) throw new BusinessException("仅待审批申领可生成审批草稿");
        AssetQueryDTO query = new AssetQueryDTO();
        query.setCategoryId(apply.getCategoryId());
        query.setStatus(1);
        query.setPage(1);
        query.setPageSize(100);
        List<AssetVO> candidates = assetService.pageAssets(query).getRecords();
        if (candidates.size() < apply.getApplyCount()) throw new BusinessException("可分配库存不足");
        List<AssetVO> selected = candidates.stream()
            .sorted(java.util.Comparator.comparing(AssetVO::getPurchaseDate,
                java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
            .limit(apply.getApplyCount()).toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("applyId", apply.getApplyId());
        result.put("applyVersion", apply.getVersion());
        result.put("applyCount", apply.getApplyCount());
        result.put("assetIds", selected.stream().map(AssetVO::getAssetId).toList());
        result.put("assetVersions", selected.stream().collect(java.util.stream.Collectors.toMap(
            item -> String.valueOf(item.getAssetId()), AssetVO::getVersion)));
        result.put("reason", "优先选择同分类且购置日期较早的在库资产");
        return decisionSupport(apply, candidates, selected).enrich(result);
    }

    private AiDecisionSupport decisionSupport(AssetApplyVO apply, List<AssetVO> candidates, List<AssetVO> selected) {
        List<AiEvidence> evidence = new ArrayList<>();
        evidence.add(new AiEvidence(
            "RULE_CHECK",
            "asset_apply",
            String.valueOf(apply.getApplyId()),
            "APPLY_STATUS_PENDING",
            "申领单当前处于待审批状态",
            "允许生成待人工确认的审批草稿"
        ));
        evidence.add(new AiEvidence(
            "AGGREGATE",
            "asset_category",
            String.valueOf(apply.getCategoryId()),
            "IN_STOCK_COUNT_SUFFICIENT",
            "同分类在库资产 " + candidates.size() + " 台，申领数量 " + apply.getApplyCount() + " 台",
            "当前库存数量满足本次申领"
        ));
        selected.forEach(asset -> evidence.add(new AiEvidence(
            "RULE_CHECK",
            "asset",
            String.valueOf(asset.getAssetId()),
            "ASSET_IN_STOCK_CATEGORY_MATCH",
            "候选资产为同分类在库资产",
            "符合本次草稿的基础分配资格"
        )));

        boolean completePurchaseDates = selected.stream().allMatch(asset -> asset.getPurchaseDate() != null);
        int confidence = completePurchaseDates ? 95 : 85;
        List<String> risks = candidates.size() == apply.getApplyCount()
            ? List.of("分配后同分类在库资产无剩余缓冲") : List.of();
        List<String> warnings = completePurchaseDates
            ? List.of() : List.of("部分候选资产缺少购置日期，无法完整按购置日期排序");
        return new AiDecisionSupport(
            evidence,
            confidence,
            risks,
            warnings,
            true,
            List.of("审批人必须确认资产当前状态、申领用途和实际分配清单后再执行审批")
        );
    }
}
