package com.asset.ai.tool.impl;

import com.asset.ai.security.AiDataSanitizer;
import com.asset.ai.tool.AiDecisionSupport;
import com.asset.ai.tool.AiEvidence;
import com.asset.ai.tool.AiTool;
import com.asset.ai.tool.AiToolIdempotencyPolicy;
import com.asset.ai.tool.AiToolMetadata;
import com.asset.ai.tool.AiToolSchemas;
import com.asset.ai.tool.AiToolSideEffect;
import com.asset.ai.tool.ToolRiskLevel;
import com.asset.common.BusinessException;
import com.asset.service.asset.AssetRepairService;
import com.asset.service.asset.AssetService;
import com.asset.entity.asset.AssetRepair;
import com.asset.vo.asset.AssetVO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RepairHistoryTool implements AiTool {
    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 50;

    private final AssetService assetService;
    private final AssetRepairService repairService;
    private final AiDataSanitizer sanitizer;

    @Override
    public AiToolMetadata metadata() {
        Map<String, Object> outputProperties = new LinkedHashMap<>();
        outputProperties.put("assetId", AiToolSchemas.integer("资产 ID"));
        outputProperties.put("assetVersion", AiToolSchemas.integer("资产当前版本"));
        outputProperties.put("records", AiToolSchemas.array("已脱敏维修历史"));
        outputProperties.put("total", AiToolSchemas.integer("维修历史总数"));
        outputProperties.put("truncated", AiToolSchemas.bool("是否因条数上限截断"));
        outputProperties.putAll(AiToolSchemas.decisionSupportProperties());
        return new AiToolMetadata(
            "repair.getHistory",
            "按权限查询指定资产的脱敏维修历史，不返回图片、报修人或维修人员身份字段",
            AiToolSchemas.object(Map.of(
                "assetId", AiToolSchemas.integer("资产 ID"),
                "limit", AiToolSchemas.boundedInteger("最大返回条数", 1, MAX_LIMIT)
            ), List.of("assetId")),
            AiToolSchemas.object(outputProperties,
                List.of("assetId", "records", "total", "truncated", "evidence", "confidence", "requiresHumanAction")),
            "asset:repair:list",
            ToolRiskLevel.READ,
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
        Long assetId = requiredLong(input, "assetId");
        int limit = optionalLimit(input);
        AssetVO asset = assetService.getAssetDetail(assetId);
        List<AssetRepair> allRecords = repairService.listRepairHistoryByAssetIds(List.of(assetId));
        List<Map<String, Object>> records = allRecords.stream().limit(limit).map(this::sanitizeRecord).toList();
        boolean truncated = allRecords.size() > records.size();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("assetId", asset.getAssetId());
        result.put("assetVersion", asset.getVersion());
        result.put("records", records);
        result.put("total", allRecords.size());
        result.put("truncated", truncated);
        return decisionSupport(assetId, allRecords, truncated).enrich(result);
    }

    private Map<String, Object> sanitizeRecord(AssetRepair repair) {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("repairId", repair.getRepairId());
        record.put("repairNo", repair.getRepairNo());
        record.put("status", repair.getStatus());
        record.put("faultDescription", limitedSanitized(repair.getFaultDesc()));
        record.put("repairDescription", limitedSanitized(repair.getRepairDesc()));
        record.put("repairCost", repair.getRepairCost());
        record.put("completeTime", repair.getCompleteTime() == null ? null : repair.getCompleteTime().toString());
        record.put("createTime", repair.getCreateTime() == null ? null : repair.getCreateTime().toString());
        return Collections.unmodifiableMap(record);
    }

    private AiDecisionSupport decisionSupport(Long assetId, List<AssetRepair> records, boolean truncated) {
        long openCount = records.stream().filter(item -> item.getStatus() != null && item.getStatus() != 3).count();
        List<AiEvidence> evidence = new ArrayList<>();
        evidence.add(new AiEvidence(
            "AGGREGATE", "asset", String.valueOf(assetId), "REPAIR_HISTORY_COUNT",
            "当前可访问数据中维修历史共 " + records.size() + " 条",
            records.isEmpty() ? "未发现维修历史" : "已取得用于审批分析的维修历史汇总"
        ));
        if (!records.isEmpty()) {
            evidence.add(new AiEvidence(
                "AGGREGATE", "asset", String.valueOf(assetId), "OPEN_REPAIR_COUNT",
                "未完成维修记录 " + openCount + " 条",
                openCount == 0 ? "当前维修历史均已完成" : "存在未完成维修记录，需要人工核对"
            ));
        }
        List<String> risks = new ArrayList<>();
        if (records.size() >= 2) risks.add("该资产存在多次维修历史，审批分配前应关注可靠性");
        if (openCount > 0) risks.add("该资产存在未完成维修记录");
        List<String> warnings = truncated ? List.of("维修历史超过返回上限，当前输出已截断") : List.of();
        boolean requiresHumanAction = !risks.isEmpty() || truncated;
        List<String> humanActions = requiresHumanAction
            ? List.of("人工核对完整维修工单和资产当前状态后再用于审批判断") : List.of();
        return new AiDecisionSupport(
            evidence,
            truncated ? 85 : 95,
            risks,
            warnings,
            requiresHumanAction,
            humanActions
        );
    }

    private String limitedSanitized(String value) {
        String sanitized = sanitizer.sanitizeText(value);
        if (sanitized == null || sanitized.length() <= 500) return sanitized;
        return sanitized.substring(0, 500);
    }

    private int optionalLimit(Map<String, Object> input) {
        if (input == null || input.get("limit") == null) return DEFAULT_LIMIT;
        try {
            int value = input.get("limit") instanceof Number number
                ? number.intValue() : Integer.parseInt(String.valueOf(input.get("limit")));
            if (value < 1 || value > MAX_LIMIT) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException ex) {
            throw new BusinessException("limit 必须为 1 至 " + MAX_LIMIT + " 的整数");
        }
    }

    private Long requiredLong(Map<String, Object> input, String field) {
        if (input == null || input.get(field) == null) throw new BusinessException(field + " 不能为空");
        try {
            long value = input.get(field) instanceof Number number
                ? number.longValue() : Long.parseLong(String.valueOf(input.get(field)));
            if (value < 1) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException ex) {
            throw new BusinessException(field + " 必须为正整数");
        }
    }
}