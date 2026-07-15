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
import com.asset.common.PageResult;
import com.asset.common.enums.ApplyStatus;
import com.asset.common.enums.AssetStatus;
import com.asset.dto.asset.AssetQueryDTO;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetRepairService;
import com.asset.service.asset.AssetService;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.entity.asset.AssetRepair;
import com.asset.vo.asset.AssetVO;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ApplyEvaluationTool implements AiTool {
    private static final int CANDIDATE_SCAN_LIMIT = 100;
    private static final int ASSESSMENT_OUTPUT_LIMIT = 20;

    private final AssetApplyService applyService;
    private final AssetService assetService;
    private final AssetRepairService repairService;

    @Override
    public AiToolMetadata metadata() {
        Map<String, Object> outputProperties = new LinkedHashMap<>();
        outputProperties.put("applyId", AiToolSchemas.integer("申领单 ID"));
        outputProperties.put("applyVersion", AiToolSchemas.integer("申领单当前版本"));
        outputProperties.put("applyCount", AiToolSchemas.integer("申领数量"));
        outputProperties.put("inventoryTotal", AiToolSchemas.integer("同分类在库资产总数"));
        outputProperties.put("evaluatedCandidateCount", AiToolSchemas.integer("本次实际评估的候选资产数量"));
        outputProperties.put("evaluation", AiToolSchemas.string("服务端规则评估状态，不是最终审批结论"));
        outputProperties.put("canPrepareDraft", AiToolSchemas.bool("当前数据是否足以继续生成审批草稿"));
        outputProperties.put("recommendedAssetIds", AiToolSchemas.array("建议进入模拟或草稿的资产 ID", AiToolSchemas.integer("资产 ID")));
        outputProperties.put("recommendedAssetVersions", AiToolSchemas.any("建议资产版本快照"));
        outputProperties.put("candidateAssessments", AiToolSchemas.array("候选资产的确定性规则评估摘要"));
        outputProperties.put("reason", AiToolSchemas.string("服务端规则说明"));
        outputProperties.putAll(AiToolSchemas.decisionSupportProperties());
        return new AiToolMetadata(
            "apply.evaluate",
            "基于待审批申领、同分类库存和候选资产维修历史进行确定性评估，不生成最终审批结果",
            AiToolSchemas.object(Map.of(
                "applyId", AiToolSchemas.integer("申领单 ID")
            ), List.of("applyId")),
            AiToolSchemas.object(outputProperties, List.of(
                "applyId", "applyVersion", "applyCount", "inventoryTotal", "evaluation", "canPrepareDraft",
                "recommendedAssetIds", "recommendedAssetVersions", "evidence", "confidence", "requiresHumanAction")),
            "asset:apply:approve",
            ToolRiskLevel.ANALYZE,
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
        AssetApplyVO apply = applyService.getApplyDetail(applyId);
        requirePendingApply(apply);
        requireValidApplyCount(apply);

        AssetQueryDTO query = new AssetQueryDTO();
        query.setCategoryId(apply.getCategoryId());
        query.setStatus(AssetStatus.IN_STOCK.getCode());
        query.setPage(1);
        query.setPageSize(CANDIDATE_SCAN_LIMIT);
        PageResult<AssetVO> page = assetService.pageAssets(query);
        List<AssetVO> candidates = page.getRecords() == null ? List.of() : page.getRecords();
        long inventoryTotal = page.getTotal() == null ? candidates.size() : page.getTotal();

        List<AssetRepair> repairHistory = repairService.listRepairHistoryByAssetIds(
            candidates.stream().map(AssetVO::getAssetId).toList());
        Map<Long, List<AssetRepair>> repairsByAsset = repairHistory.stream()
            .collect(Collectors.groupingBy(AssetRepair::getAssetId));
        List<CandidateAssessment> assessments = candidates.stream()
            .map(asset -> assess(asset, repairsByAsset.getOrDefault(asset.getAssetId(), List.of())))
            .sorted(candidateComparator())
            .toList();

        boolean completeCandidateScan = inventoryTotal <= candidates.size();
        boolean canPrepareDraft = inventoryTotal >= apply.getApplyCount() && assessments.size() >= apply.getApplyCount();
        List<CandidateAssessment> recommended = canPrepareDraft
            ? assessments.stream().limit(apply.getApplyCount()).toList() : List.of();
        String evaluation = canPrepareDraft ? "DRAFT_READY"
            : inventoryTotal < apply.getApplyCount() ? "INSUFFICIENT_INVENTORY" : "CANDIDATE_SCAN_INCOMPLETE";

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("applyId", apply.getApplyId());
        result.put("applyVersion", apply.getVersion());
        result.put("applyCount", apply.getApplyCount());
        result.put("inventoryTotal", inventoryTotal);
        result.put("evaluatedCandidateCount", assessments.size());
        result.put("evaluation", evaluation);
        result.put("canPrepareDraft", canPrepareDraft);
        result.put("recommendedAssetIds", recommended.stream().map(CandidateAssessment::assetId).toList());
        result.put("recommendedAssetVersions", recommended.stream().collect(Collectors.toMap(
            item -> String.valueOf(item.assetId()), CandidateAssessment::assetVersion,
            (left, right) -> left, LinkedHashMap::new)));
        result.put("candidateAssessments", assessments.stream().limit(ASSESSMENT_OUTPUT_LIMIT)
            .map(CandidateAssessment::toOutput).toList());
        result.put("reason", "候选资产按未完成维修数、历史维修次数、购置日期和资产 ID 依次排序；评估结果不等于批准或拒绝");
        return decisionSupport(apply, inventoryTotal, assessments, recommended, completeCandidateScan, canPrepareDraft)
            .enrich(result);
    }

    private CandidateAssessment assess(AssetVO asset, List<AssetRepair> repairs) {
        long openRepairCount = repairs.stream()
            .filter(item -> item.getStatus() != null && item.getStatus() != 3)
            .count();
        return new CandidateAssessment(
            asset.getAssetId(),
            asset.getVersion(),
            asset.getPurchaseDate(),
            repairs.size(),
            openRepairCount
        );
    }

    private Comparator<CandidateAssessment> candidateComparator() {
        return Comparator.comparingLong(CandidateAssessment::openRepairCount)
            .thenComparingInt(CandidateAssessment::repairCount)
            .thenComparing(CandidateAssessment::purchaseDate,
                Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(CandidateAssessment::assetId);
    }

    private AiDecisionSupport decisionSupport(
        AssetApplyVO apply,
        long inventoryTotal,
        List<CandidateAssessment> assessments,
        List<CandidateAssessment> recommended,
        boolean completeCandidateScan,
        boolean canPrepareDraft
    ) {
        List<AiEvidence> evidence = new ArrayList<>();
        evidence.add(new AiEvidence(
            "RULE_CHECK", "asset_apply", String.valueOf(apply.getApplyId()), "APPLY_STATUS_PENDING",
            "申领单当前处于待审批状态且版本为 " + apply.getVersion(),
            "允许执行只读审批评估"
        ));
        evidence.add(new AiEvidence(
            "AGGREGATE", "asset_category", String.valueOf(apply.getCategoryId()), "IN_STOCK_COUNT",
            "同分类在库资产 " + inventoryTotal + " 台，申领数量 " + apply.getApplyCount() + " 台",
            inventoryTotal >= apply.getApplyCount() ? "库存数量满足申领" : "库存数量不足"
        ));
        long repairRecords = assessments.stream().mapToLong(CandidateAssessment::repairCount).sum();
        evidence.add(new AiEvidence(
            "AGGREGATE", "asset_category", String.valueOf(apply.getCategoryId()), "CANDIDATE_REPAIR_HISTORY",
            "已评估候选资产 " + assessments.size() + " 台，关联维修记录 " + repairRecords + " 条",
            "维修历史已纳入候选排序和风险识别"
        ));
        for (CandidateAssessment item : recommended) {
            evidence.add(new AiEvidence(
                "RULE_CHECK", "asset", String.valueOf(item.assetId()), "CANDIDATE_SCORE",
                "资产维修记录 " + item.repairCount() + " 条，未完成维修记录 " + item.openRepairCount() + " 条，版本 " + item.assetVersion(),
                "该资产按服务端确定性规则进入建议候选清单"
            ));
        }

        List<String> risks = new ArrayList<>();
        if (inventoryTotal < apply.getApplyCount()) {
            risks.add("同分类在库资产不足，当前不能形成完整分配清单");
        }
        if (recommended.stream().anyMatch(item -> item.repairCount() >= 2)) {
            risks.add("建议候选中存在多次维修资产，需要关注可靠性");
        }
        if (recommended.stream().anyMatch(item -> item.openRepairCount() > 0)) {
            risks.add("建议候选中存在未完成维修记录，与在库状态可能存在业务数据冲突");
        }

        List<String> warnings = new ArrayList<>();
        if (!completeCandidateScan) warnings.add("在库候选超过单次评估上限，当前只评估前 100 台");
        if (assessments.size() > ASSESSMENT_OUTPUT_LIMIT) warnings.add("候选评估摘要只返回排序后的前 20 台");
        if (assessments.stream().anyMatch(item -> item.purchaseDate() == null)) {
            warnings.add("部分候选资产缺少购置日期，排序时已后置处理");
        }

        List<String> humanActions = new ArrayList<>();
        humanActions.add("审批人必须核对申领用途、库存现状和建议资产清单，不能将评估状态视为最终审批结果");
        if (!canPrepareDraft) {
            humanActions.add("补充可分配库存或缩小候选范围后重新评估");
        }
        return new AiDecisionSupport(
            evidence,
            completeCandidateScan ? 95 : 85,
            risks,
            warnings,
            true,
            humanActions
        );
    }

    private void requirePendingApply(AssetApplyVO apply) {
        if (apply.getStatus() == null || apply.getStatus() != ApplyStatus.PENDING.getCode()) {
            throw new BusinessException(409, "仅待审批申领可执行审批评估");
        }
    }

    private void requireValidApplyCount(AssetApplyVO apply) {
        if (apply.getApplyCount() == null || apply.getApplyCount() < 1) {
            throw new BusinessException(409, "申领数量无效，无法执行审批评估");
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

    private record CandidateAssessment(
        Long assetId,
        Integer assetVersion,
        LocalDate purchaseDate,
        int repairCount,
        long openRepairCount
    ) {
        private Map<String, Object> toOutput() {
            Map<String, Object> output = new LinkedHashMap<>();
            output.put("assetId", assetId);
            output.put("assetVersion", assetVersion);
            output.put("purchaseDate", purchaseDate == null ? null : purchaseDate.toString());
            output.put("repairCount", repairCount);
            output.put("openRepairCount", openRepairCount);
            return java.util.Collections.unmodifiableMap(output);
        }
    }
}