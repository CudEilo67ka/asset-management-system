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
import com.asset.common.enums.ApplyStatus;
import com.asset.common.enums.AssetStatus;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetService;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.vo.asset.AssetVO;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AssetAssignSimulationTool implements AiTool {
    private final AssetApplyService applyService;
    private final AssetService assetService;

    @Override
    public AiToolMetadata metadata() {
        Map<String, Object> inputProperties = new LinkedHashMap<>();
        inputProperties.put("applyId", AiToolSchemas.integer("申领单 ID"));
        inputProperties.put("applyVersion", AiToolSchemas.integer("生成模拟时使用的申领单版本"));
        inputProperties.put("assetIds", AiToolSchemas.array("拟分配资产 ID 列表", AiToolSchemas.integer("资产 ID")));
        inputProperties.put("assetVersions", AiToolSchemas.any("资产 ID 到版本号的快照映射"));

        Map<String, Object> outputProperties = new LinkedHashMap<>();
        outputProperties.put("applyId", AiToolSchemas.integer("申领单 ID"));
        outputProperties.put("applyVersion", AiToolSchemas.integer("已校验的申领单当前版本"));
        outputProperties.put("assetIds", AiToolSchemas.array("已通过模拟校验的资产 ID 列表", AiToolSchemas.integer("资产 ID")));
        outputProperties.put("assetVersions", AiToolSchemas.any("已校验的资产当前版本映射"));
        outputProperties.put("eligible", AiToolSchemas.bool("当前数据快照是否满足分配前置条件"));
        outputProperties.put("simulatedApplyStatus", AiToolSchemas.integer("模拟执行后的申领单状态"));
        outputProperties.put("simulatedAssetStatus", AiToolSchemas.integer("模拟执行后的资产状态"));
        outputProperties.put("reason", AiToolSchemas.string("服务端规则模拟说明"));
        outputProperties.putAll(AiToolSchemas.decisionSupportProperties());

        return new AiToolMetadata(
            "asset.simulateAssign",
            "校验申领单、候选资产和版本快照并模拟资产分配，不写业务状态",
            AiToolSchemas.object(inputProperties, List.of("applyId", "applyVersion", "assetIds", "assetVersions")),
            AiToolSchemas.object(outputProperties, List.of(
                "applyId", "applyVersion", "assetIds", "assetVersions", "eligible",
                "simulatedApplyStatus", "simulatedAssetStatus", "evidence", "confidence", "requiresHumanAction")),
            "asset:apply:approve",
            ToolRiskLevel.SIMULATE,
            AiToolSideEffect.NONE,
            false,
            10,
            AiToolIdempotencyPolicy.READ_ONLY,
            Set.of(),
            true
        );
    }

    @Override
    public Object execute(Map<String, Object> input) {
        Long applyId = requiredLong(input, "applyId");
        Integer expectedApplyVersion = requiredInteger(input, "applyVersion");
        List<Long> assetIds = requiredLongList(input, "assetIds");
        Map<?, ?> expectedAssetVersions = requiredMap(input, "assetVersions");

        AssetApplyVO apply = applyService.getApplyDetail(applyId);
        requirePendingApply(apply);
        requireVersion("申领单", expectedApplyVersion, apply.getVersion());
        requireCandidateCount(apply, assetIds);

        List<AssetVO> assets = new ArrayList<>();
        Map<String, Integer> currentAssetVersions = new LinkedHashMap<>();
        for (Long assetId : assetIds) {
            AssetVO asset = assetService.getAssetDetail(assetId);
            requireAssignableAsset(apply, asset);
            Integer expectedAssetVersion = requiredAssetVersion(expectedAssetVersions, assetId);
            requireVersion("资产 " + assetId, expectedAssetVersion, asset.getVersion());
            assets.add(asset);
            currentAssetVersions.put(String.valueOf(assetId), asset.getVersion());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("applyId", apply.getApplyId());
        result.put("applyVersion", apply.getVersion());
        result.put("assetIds", List.copyOf(assetIds));
        result.put("assetVersions", Map.copyOf(currentAssetVersions));
        result.put("eligible", true);
        result.put("simulatedApplyStatus", ApplyStatus.ASSIGNED.getCode());
        result.put("simulatedAssetStatus", AssetStatus.IN_USE.getCode());
        result.put("reason", "当前数据快照满足待审批、数量一致、同分类在库和版本一致规则；本结果仅用于模拟");
        return decisionSupport(apply, assets).enrich(result);
    }

    private void requirePendingApply(AssetApplyVO apply) {
        if (apply.getStatus() == null || apply.getStatus() != ApplyStatus.PENDING.getCode()) {
            throw new BusinessException(409, "仅待审批申领可模拟分配");
        }
    }

    private void requireCandidateCount(AssetApplyVO apply, List<Long> assetIds) {
        if (apply.getApplyCount() == null || apply.getApplyCount() < 1) {
            throw new BusinessException(409, "申领数量无效，无法模拟分配");
        }
        if (new LinkedHashSet<>(assetIds).size() != assetIds.size()) {
            throw new BusinessException("拟分配资产列表不能包含重复项");
        }
        if (assetIds.size() != apply.getApplyCount()) {
            throw new BusinessException("拟分配资产数量必须等于申领数量");
        }
    }

    private void requireAssignableAsset(AssetApplyVO apply, AssetVO asset) {
        if (asset.getStatus() == null || asset.getStatus() != AssetStatus.IN_STOCK.getCode()) {
            throw new BusinessException(409, "资产 " + asset.getAssetId() + " 当前不是在库状态");
        }
        if (apply.getCategoryId() != null && !Objects.equals(apply.getCategoryId(), asset.getCategoryId())) {
            throw new BusinessException(409, "资产 " + asset.getAssetId() + " 分类与申领分类不一致");
        }
    }

    private void requireVersion(String objectName, Integer expectedVersion, Integer currentVersion) {
        if (!Objects.equals(expectedVersion, currentVersion)) {
            throw new BusinessException(409, objectName + "版本已变化，请重新获取当前数据后再模拟");
        }
    }

    private AiDecisionSupport decisionSupport(AssetApplyVO apply, List<AssetVO> assets) {
        List<AiEvidence> evidence = new ArrayList<>();
        evidence.add(new AiEvidence(
            "RULE_CHECK", "asset_apply", String.valueOf(apply.getApplyId()), "APPLY_PENDING_VERSION_MATCH",
            "申领单处于待审批状态且版本为 " + apply.getVersion(),
            "申领单状态与版本满足本次模拟前置条件"
        ));
        evidence.add(new AiEvidence(
            "RULE_CHECK", "asset_apply", String.valueOf(apply.getApplyId()), "APPLY_COUNT_MATCH",
            "申领数量与拟分配资产数量均为 " + apply.getApplyCount(),
            "拟分配资产数量满足整单审批规则"
        ));
        for (AssetVO asset : assets) {
            evidence.add(new AiEvidence(
                "RULE_CHECK", "asset", String.valueOf(asset.getAssetId()), "ASSET_ASSIGNABLE_VERSION_MATCH",
                "资产为同分类在库状态且版本为 " + asset.getVersion(),
                "资产满足当前数据快照下的分配前置条件"
            ));
        }
        return new AiDecisionSupport(
            evidence,
            95,
            List.of("模拟完成后到正式确认前，申领单或资产状态仍可能发生变化"),
            List.of("模拟结果不会写入申领单、资产或申领明细"),
            true,
            List.of("审批人确认申领用途和资产清单后，必须通过正式确认链路重新校验并执行")
        );
    }

    private Long requiredLong(Map<String, Object> input, String field) {
        Object value = requiredValue(input, field);
        try {
            long parsed = value instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(value));
            if (parsed < 1) throw new NumberFormatException();
            return parsed;
        } catch (NumberFormatException ex) {
            throw new BusinessException(field + " 必须为正整数");
        }
    }

    private Integer requiredInteger(Map<String, Object> input, String field) {
        Object value = requiredValue(input, field);
        try {
            return value instanceof Number number ? number.intValue() : Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException ex) {
            throw new BusinessException(field + " 必须为整数");
        }
    }

    private List<Long> requiredLongList(Map<String, Object> input, String field) {
        Object value = requiredValue(input, field);
        if (!(value instanceof List<?> values) || values.isEmpty()) {
            throw new BusinessException(field + " 必须为非空数组");
        }
        return values.stream().map(item -> {
            try {
                long parsed = item instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(item));
                if (parsed < 1) throw new NumberFormatException();
                return parsed;
            } catch (NumberFormatException ex) {
                throw new BusinessException(field + " 只能包含正整数");
            }
        }).toList();
    }

    private Map<?, ?> requiredMap(Map<String, Object> input, String field) {
        Object value = requiredValue(input, field);
        if (!(value instanceof Map<?, ?> values)) {
            throw new BusinessException(field + " 必须为对象");
        }
        return values;
    }

    private Integer requiredAssetVersion(Map<?, ?> versions, Long assetId) {
        Object value = versions.get(String.valueOf(assetId));
        if (value == null) value = versions.get(assetId);
        if (value == null) throw new BusinessException("缺少资产 " + assetId + " 的版本快照");
        try {
            return value instanceof Number number ? number.intValue() : Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException ex) {
            throw new BusinessException("资产 " + assetId + " 的版本快照必须为整数");
        }
    }

    private Object requiredValue(Map<String, Object> input, String field) {
        if (input == null || input.get(field) == null) {
            throw new BusinessException(field + " 不能为空");
        }
        return input.get(field);
    }
}
