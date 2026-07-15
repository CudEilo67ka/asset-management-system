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
import com.asset.common.PageResult;
import com.asset.common.enums.AssetStatus;
import com.asset.dto.asset.AssetQueryDTO;
import com.asset.entity.asset.AssetCategory;
import com.asset.entity.asset.AssetRepair;
import com.asset.entity.asset.AssetReturn;
import com.asset.entity.asset.AssetScrap;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysUser;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.asset.service.asset.AssetRepairService;
import com.asset.service.asset.AssetReturnService;
import com.asset.service.asset.AssetScrapService;
import com.asset.service.asset.AssetService;
import com.asset.vo.asset.AssetVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class AssetDataQualityTool implements AiTool {
    private static final int PAGE_SIZE = 500;
    private static final int MAX_ASSETS = 10_000;
    private static final int MAX_ISSUES = 1_000;
    private static final BigDecimal MONEY_TOLERANCE = new BigDecimal("0.01");

    private final AssetService assetService;
    private final AssetCategoryMapper categoryMapper;
    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;
    private final AssetRepairService repairService;
    private final AssetReturnService returnService;
    private final AssetScrapService scrapService;
    private final AiDataSanitizer sanitizer;

    @Override
    public AiToolMetadata metadata() {
        Map<String, Object> outputProperties = new LinkedHashMap<>();
        outputProperties.put("snapshotAssetCount", AiToolSchemas.integer("本次分析的资产快照数量"));
        outputProperties.put("issueCount", AiToolSchemas.integer("发现的问题数量"));
        outputProperties.put("truncated", AiToolSchemas.bool("问题或资产是否因保护上限被截断"));
        outputProperties.put("issues", AiToolSchemas.array("数据质量问题项"));
        outputProperties.put("ruleSummary", AiToolSchemas.object(Map.of(), List.of()));
        outputProperties.putAll(AiToolSchemas.decisionSupportProperties());
        return new AiToolMetadata(
            "asset.analyzeDataQuality",
            "按当前资产列表权限只读扫描资产主数据、关联关系和维修归还报废状态，不修改任何业务数据",
            AiToolSchemas.object(Map.of(
                "keyword", AiToolSchemas.string("资产名称、编码、品牌或型号关键词"),
                "categoryId", AiToolSchemas.integer("资产分类 ID"),
                "deptId", AiToolSchemas.integer("使用部门 ID"),
                "userId", AiToolSchemas.integer("使用人 ID"),
                "status", AiToolSchemas.integer("资产状态")
            ), List.of()),
            AiToolSchemas.object(outputProperties, List.of(
                "snapshotAssetCount", "issueCount", "issues", "evidence", "confidence", "requiresHumanAction"
            )),
            "asset:asset:list",
            ToolRiskLevel.ANALYZE,
            AiToolSideEffect.NONE,
            false,
            30,
            AiToolIdempotencyPolicy.READ_ONLY,
            Set.of(),
            true
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Object execute(Map<String, Object> input) {
        List<AssetVO> assets = loadAssets(input);
        assets = assets.stream()
            .filter(asset -> asset != null && asset.getAssetId() != null)
            .sorted(Comparator.comparing(AssetVO::getAssetId))
            .toList();

        Map<Long, AssetCategory> categories = loadCategories(assets);
        Map<Long, SysDept> departments = loadDepartments(assets);
        Map<Long, SysUser> users = loadUsers(assets);
        Map<Long, List<AssetRepair>> repairs = groupRepairs(assets);
        Map<Long, List<AssetReturn>> returns = groupReturns(assets);
        Map<Long, List<AssetScrap>> scraps = groupScraps(assets);

        IssueCollector collector = new IssueCollector();
        for (AssetVO asset : assets) {
            checkRequiredFields(asset, collector);
            checkAssociations(asset, categories, departments, users, collector);
            checkAmountsAndDates(asset, collector);
            checkStatusRelations(asset, repairs.getOrDefault(asset.getAssetId(), List.of()),
                returns.getOrDefault(asset.getAssetId(), List.of()),
                scraps.getOrDefault(asset.getAssetId(), List.of()), collector);
        }
        checkDuplicates(assets, collector);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("snapshotAssetCount", assets.size());
        result.put("issueCount", collector.detectedCount);
        result.put("truncated", collector.truncated || assets.size() >= MAX_ASSETS);
        result.put("issues", collector.issues);
        result.put("ruleSummary", collector.ruleSummary());

        List<AiEvidence> evidence = collector.evidence;
        if (evidence.isEmpty()) {
            evidence = List.of(new AiEvidence(
                "DATA_QUALITY_SNAPSHOT",
                "asset_snapshot",
                "snapshot-" + assets.size(),
                "QUALITY_SCAN_COMPLETED",
                "已读取当前资产列表权限范围内的资产快照，共 " + assets.size() + " 条",
                "本次快照未发现需要列入问题清单的规则异常"
            ));
        }
        List<String> risks = new ArrayList<>();
        if (collector.hasSeverity("CRITICAL") || collector.hasSeverity("HIGH")) {
            risks.add("存在需要人工优先核查的高风险数据质量问题");
        }
        if (collector.hasRulePrefix("DUPLICATE")) {
            risks.add("存在疑似重复资产，修复前应核对实物和资产编码");
        }
        if (collector.hasRulePrefix("STATUS")) {
            risks.add("资产状态与业务单据可能不一致，不能仅依据分析结果直接改状态");
        }
        List<String> warnings = new ArrayList<>();
        if (assets.isEmpty()) warnings.add("当前筛选条件下没有可分析的资产");
        if (collector.truncated || assets.size() >= MAX_ASSETS) {
            warnings.add("结果达到保护上限，仅展示部分扫描结果；请缩小筛选范围后重新分析");
        }
        if (collector.detectedCount == 0 && warnings.isEmpty()) {
            warnings.add("规则扫描未发现第一版覆盖范围内的异常，不代表不存在未覆盖的数据问题");
        }
        int confidence = confidence(assets.size(), collector.detectedCount, collector.truncated);
        boolean requiresHumanAction = collector.detectedCount > 0;
        List<String> humanActions = requiresHumanAction
            ? List.of("人工核对问题资产、关联主数据和对应业务单据",
                "修复后重新运行数据质量分析并保留复核记录")
            : List.of();
        return new AiDecisionSupport(evidence, confidence, risks, warnings, requiresHumanAction, humanActions)
            .enrich(result);
    }

    private List<AssetVO> loadAssets(Map<String, Object> input) {
        AssetQueryDTO query = new AssetQueryDTO();
        query.setPage(1);
        query.setPageSize(PAGE_SIZE);
        query.setKeyword(text(input, "keyword"));
        query.setCategoryId(longValue(input, "categoryId"));
        query.setDeptId(longValue(input, "deptId"));
        query.setUserId(longValue(input, "userId"));
        query.setStatus(intValue(input, "status"));

        List<AssetVO> assets = new ArrayList<>();
        int page = 1;
        long total = Long.MAX_VALUE;
        while (page <= 100 && assets.size() < MAX_ASSETS && assets.size() < total) {
            query.setPage(page);
            PageResult<AssetVO> result = assetService.pageAssets(query);
            if (result == null || result.getRecords() == null || result.getRecords().isEmpty()) break;
            assets.addAll(result.getRecords());
            total = result.getTotal() == null ? assets.size() : result.getTotal();
            if (result.getRecords().size() < PAGE_SIZE) break;
            page++;
        }
        if (assets.size() > MAX_ASSETS) return new ArrayList<>(assets.subList(0, MAX_ASSETS));
        return assets;
    }

    private Map<Long, AssetCategory> loadCategories(List<AssetVO> assets) {
        Set<Long> ids = assets.stream().map(AssetVO::getCategoryId).filter(value -> value != null).collect(Collectors.toSet());
        return ids.isEmpty() ? Map.of() : byId(categoryMapper.selectBatchIds(ids), AssetCategory::getCategoryId);
    }

    private Map<Long, SysDept> loadDepartments(List<AssetVO> assets) {
        Set<Long> ids = assets.stream().map(AssetVO::getDeptId).filter(value -> value != null).collect(Collectors.toSet());
        return ids.isEmpty() ? Map.of() : byId(deptMapper.selectBatchIds(ids), SysDept::getDeptId);
    }

    private Map<Long, SysUser> loadUsers(List<AssetVO> assets) {
        Set<Long> ids = assets.stream().map(AssetVO::getUserId).filter(value -> value != null).collect(Collectors.toSet());
        return ids.isEmpty() ? Map.of() : byId(userMapper.selectBatchIds(ids), SysUser::getUserId);
    }

    private Map<Long, List<AssetRepair>> groupRepairs(List<AssetVO> assets) {
        List<Long> ids = assetIds(assets);
        if (ids.isEmpty()) return Map.of();
        List<AssetRepair> records = repairService.list(new LambdaQueryWrapper<AssetRepair>().in(AssetRepair::getAssetId, ids));
        return records == null ? Map.of() : records.stream().filter(record -> record.getAssetId() != null)
            .sorted(Comparator.comparing(AssetRepair::getRepairId, Comparator.nullsLast(Long::compareTo)))
            .collect(Collectors.groupingBy(AssetRepair::getAssetId, LinkedHashMap::new, Collectors.toList()));
    }

    private Map<Long, List<AssetReturn>> groupReturns(List<AssetVO> assets) {
        List<Long> ids = assetIds(assets);
        if (ids.isEmpty()) return Map.of();
        List<AssetReturn> records = returnService.list(new LambdaQueryWrapper<AssetReturn>().in(AssetReturn::getAssetId, ids));
        return records == null ? Map.of() : records.stream().filter(record -> record.getAssetId() != null)
            .sorted(Comparator.comparing(AssetReturn::getReturnId, Comparator.nullsLast(Long::compareTo)))
            .collect(Collectors.groupingBy(AssetReturn::getAssetId, LinkedHashMap::new, Collectors.toList()));
    }

    private Map<Long, List<AssetScrap>> groupScraps(List<AssetVO> assets) {
        List<Long> ids = assetIds(assets);
        if (ids.isEmpty()) return Map.of();
        List<AssetScrap> records = scrapService.list(new LambdaQueryWrapper<AssetScrap>().in(AssetScrap::getAssetId, ids));
        return records == null ? Map.of() : records.stream().filter(record -> record.getAssetId() != null)
            .sorted(Comparator.comparing(AssetScrap::getScrapId, Comparator.nullsLast(Long::compareTo)))
            .collect(Collectors.groupingBy(AssetScrap::getAssetId, LinkedHashMap::new, Collectors.toList()));
    }

    private void checkRequiredFields(AssetVO asset, IssueCollector collector) {
        if (!StringUtils.hasText(asset.getAssetCode())) issue(asset, collector, "REQUIRED_ASSET_CODE", "HIGH", 98,
            "资产编码缺失", "补充唯一资产编码并核对编码重复性", "资产主数据缺少资产编码");
        if (!StringUtils.hasText(asset.getAssetName())) issue(asset, collector, "REQUIRED_ASSET_NAME", "HIGH", 98,
            "资产名称缺失", "补充资产名称并人工核对实物", "资产主数据缺少资产名称");
        if (asset.getCategoryId() == null) issue(asset, collector, "REQUIRED_CATEGORY", "HIGH", 98,
            "资产分类缺失", "补充有效资产分类", "资产没有关联资产分类");
        if (!StringUtils.hasText(asset.getUnit())) issue(asset, collector, "REQUIRED_UNIT", "MEDIUM", 95,
            "计量单位缺失", "补充计量单位", "资产没有计量单位");
        if (asset.getQuantity() == null || asset.getQuantity() < 1) issue(asset, collector, "INVALID_QUANTITY", "HIGH", 97,
            "资产数量必须大于等于 1", "修正资产数量并核对总价", "资产数量为 " + asset.getQuantity());
        if (asset.getStatus() == null || !validAssetStatus(asset.getStatus())) issue(asset, collector, "INVALID_ASSET_STATUS", "CRITICAL", 99,
            "资产状态为空或不在系统定义范围", "按现有状态流转规则人工核对后修正", "资产状态值为 " + asset.getStatus());
    }

    private void checkAssociations(AssetVO asset, Map<Long, AssetCategory> categories, Map<Long, SysDept> departments,
                                   Map<Long, SysUser> users, IssueCollector collector) {
        if (asset.getCategoryId() != null) {
            AssetCategory category = categories.get(asset.getCategoryId());
            if (category == null) issue(asset, collector, "CATEGORY_REFERENCE_MISSING", "HIGH", 98,
                "资产分类关联不存在", "选择现有有效分类后人工复核", "categoryId=" + asset.getCategoryId() + " 未找到分类记录");
            else if (category.getStatus() != null && category.getStatus() == 0) issue(asset, collector, "CATEGORY_DISABLED", "MEDIUM", 95,
                "资产关联到已停用分类", "确认是否迁移到有效分类", "categoryId=" + asset.getCategoryId() + " 的分类已停用");
        }
        if (asset.getDeptId() != null) {
            SysDept dept = departments.get(asset.getDeptId());
            if (dept == null) issue(asset, collector, "DEPT_REFERENCE_MISSING", "HIGH", 98,
                "使用部门关联不存在", "选择现有有效部门后人工复核", "deptId=" + asset.getDeptId() + " 未找到部门记录");
            else if (dept.getStatus() != null && dept.getStatus() == 0) issue(asset, collector, "DEPT_DISABLED", "MEDIUM", 95,
                "资产关联到已停用部门", "确认部门归属并迁移关联", "deptId=" + asset.getDeptId() + " 的部门已停用");
        }
        if (asset.getUserId() != null) {
            SysUser user = users.get(asset.getUserId());
            if (user == null) issue(asset, collector, "USER_REFERENCE_MISSING", "HIGH", 98,
                "使用人关联不存在", "选择现有有效使用人后人工复核", "userId=" + asset.getUserId() + " 未找到用户记录");
            else {
                if (user.getStatus() != null && user.getStatus() == 0) issue(asset, collector, "USER_DISABLED", "HIGH", 96,
                    "资产关联到已停用使用人", "确认交接并关联有效使用人", "userId=" + asset.getUserId() + " 的用户已停用");
                if (asset.getDeptId() == null) issue(asset, collector, "USER_DEPT_MISSING", "HIGH", 97,
                    "资产有使用人但缺少使用部门", "补充与使用人一致的部门关联", "userId=" + asset.getUserId() + " 存在但 deptId 为空");
                else if (user.getDeptId() != null && !asset.getDeptId().equals(user.getDeptId())) issue(asset, collector, "USER_DEPT_MISMATCH", "HIGH", 97,
                    "资产部门与使用人所属部门不一致", "人工核对实际领用部门和用户归属", "asset.deptId=" + asset.getDeptId() + ", user.deptId=" + user.getDeptId());
            }
        }
    }

    private void checkAmountsAndDates(AssetVO asset, IssueCollector collector) {
        if (negative(asset.getUnitPrice())) issue(asset, collector, "NEGATIVE_UNIT_PRICE", "HIGH", 98,
            "单价不能为负数", "修正单价并核对采购凭证", "unitPrice=" + asset.getUnitPrice());
        if (negative(asset.getTotalPrice())) issue(asset, collector, "NEGATIVE_TOTAL_PRICE", "HIGH", 98,
            "总价不能为负数", "修正总价并核对采购凭证", "totalPrice=" + asset.getTotalPrice());
        if (negative(asset.getOriginalValue())) issue(asset, collector, "NEGATIVE_ORIGINAL_VALUE", "HIGH", 98,
            "资产原值不能为负数", "修正资产原值并核对财务凭证", "originalValue=" + asset.getOriginalValue());
        if (negative(asset.getAccumulatedDepreciation())) issue(asset, collector, "NEGATIVE_DEPRECIATION", "HIGH", 98,
            "累计折旧不能为负数", "核对折旧明细后修正累计折旧", "accumulatedDepreciation=" + asset.getAccumulatedDepreciation());
        if (asset.getUsefulLife() != null && asset.getUsefulLife() <= 0) issue(asset, collector, "INVALID_USEFUL_LIFE", "MEDIUM", 96,
            "预计使用年限必须大于 0", "修正预计使用年限并核对折旧规则", "usefulLife=" + asset.getUsefulLife());
        if (asset.getSalvageRate() != null && (asset.getSalvageRate().compareTo(BigDecimal.ZERO) < 0 || asset.getSalvageRate().compareTo(BigDecimal.ONE) > 0)) issue(asset, collector, "INVALID_SALVAGE_RATE", "HIGH", 98,
            "残值率必须在 0 到 1 之间", "修正残值率并核对折旧配置", "salvageRate=" + asset.getSalvageRate());
        if (asset.getAccumulatedDepreciation() != null && asset.getOriginalValue() != null
            && asset.getAccumulatedDepreciation().compareTo(asset.getOriginalValue()) > 0) issue(asset, collector, "DEPRECIATION_EXCEEDS_VALUE", "HIGH", 98,
            "累计折旧超过资产原值", "核对折旧明细、原值和资产状态", "累计折旧大于资产原值");
        if (asset.getUnitPrice() != null && asset.getQuantity() != null && asset.getTotalPrice() != null) {
            BigDecimal expected = asset.getUnitPrice().multiply(BigDecimal.valueOf(asset.getQuantity()));
            if (expected.subtract(asset.getTotalPrice()).abs().compareTo(MONEY_TOLERANCE) > 0) issue(asset, collector, "TOTAL_PRICE_MISMATCH", "MEDIUM", 96,
                "总价与单价乘数量不一致", "核对数量、单价和总价", "unitPrice*quantity=" + expected + ", totalPrice=" + asset.getTotalPrice());
        }
        LocalDate today = LocalDate.now();
        if (asset.getPurchaseDate() != null && asset.getPurchaseDate().isAfter(today)) issue(asset, collector, "PURCHASE_DATE_FUTURE", "HIGH", 98,
            "购置日期晚于当前日期", "核对采购日期和录入数据", "purchaseDate=" + asset.getPurchaseDate());
        if (asset.getPurchaseDate() != null && asset.getWarrantyEnd() != null && asset.getWarrantyEnd().isBefore(asset.getPurchaseDate())) issue(asset, collector, "WARRANTY_BEFORE_PURCHASE", "HIGH", 98,
            "保修截止日期早于购置日期", "核对购置日期和保修期限", "warrantyEnd 早于 purchaseDate");
    }

    private void checkStatusRelations(AssetVO asset, List<AssetRepair> repairs, List<AssetReturn> returns,
                                      List<AssetScrap> scraps, IssueCollector collector) {
        Integer status = asset.getStatus();
        boolean activeRepair = repairs.stream().anyMatch(item -> item.getStatus() != null && (item.getStatus() == 1 || item.getStatus() == 2));
        boolean pendingReturn = returns.stream().anyMatch(item -> item.getStatus() != null && item.getStatus() == 1);
        boolean confirmedReturn = returns.stream().anyMatch(item -> item.getStatus() != null && item.getStatus() == 2);
        boolean disposedScrap = scraps.stream().anyMatch(item -> item.getStatus() != null && item.getStatus() == 4);

        for (AssetRepair repair : repairs) {
            if (repair.getStatus() == null || repair.getStatus() < 1 || repair.getStatus() > 4) issue(asset, collector, "REPAIR_STATUS_INVALID", "HIGH", 98,
                "维修单状态无效", "按维修状态字典人工核对维修单", "repairId=" + repair.getRepairId() + ", status=" + repair.getStatus());
            if (repair.getRepairCost() != null && repair.getRepairCost().compareTo(BigDecimal.ZERO) < 0) issue(asset, collector, "REPAIR_COST_NEGATIVE", "HIGH", 98,
                "维修费用不能为负数", "核对维修费用和凭证", "repairId=" + repair.getRepairId() + ", repairCost=" + repair.getRepairCost());
            if (repair.getStatus() != null && repair.getStatus() == 3 && repair.getCompleteTime() == null) issue(asset, collector, "REPAIR_COMPLETION_MISSING", "MEDIUM", 94,
                "已完成维修单缺少完成时间", "补充完成时间或修正维修单状态", "repairId=" + repair.getRepairId() + " 状态为已完成但 completeTime 为空");
        }
        for (AssetReturn record : returns) {
            if (record.getStatus() == null || record.getStatus() < 1 || record.getStatus() > 4) issue(asset, collector, "RETURN_STATUS_INVALID", "HIGH", 98,
                "归还单状态无效", "按归还状态字典人工核对归还单", "returnId=" + record.getReturnId() + ", status=" + record.getStatus());
            if (record.getStatus() != null && record.getStatus() == 2 && record.getConfirmTime() == null) issue(asset, collector, "RETURN_CONFIRMATION_MISSING", "MEDIUM", 94,
                "已确认归还单缺少确认时间", "补充确认信息或修正归还单状态", "returnId=" + record.getReturnId() + " 已确认但 confirmTime 为空");
        }
        for (AssetScrap record : scraps) {
            if (record.getStatus() == null || record.getStatus() < 1 || record.getStatus() > 4) issue(asset, collector, "SCRAP_STATUS_INVALID", "HIGH", 98,
                "报废单状态无效", "按报废状态字典人工核对报废单", "scrapId=" + record.getScrapId() + ", status=" + record.getStatus());
            if (record.getStatus() != null && record.getStatus() == 4
                && (record.getDisposalTime() == null || record.getDisposalMethod() == null)) issue(asset, collector, "SCRAP_DISPOSAL_INCOMPLETE", "HIGH", 97,
                "已处置报废单缺少处置信息", "补充处置方式和处置时间或修正报废单状态", "scrapId=" + record.getScrapId() + " 已处置但字段不完整");
        }
        if (status != null) {
            if (status == AssetStatus.IN_STOCK.getCode() && asset.getUserId() != null) issue(asset, collector, "STATUS_STOCK_WITH_USER", "HIGH", 97,
                "在库资产仍关联使用人", "核对归还确认和资产使用人", "资产状态为在库但 userId 不为空");
            if (status == AssetStatus.IN_USE.getCode() && asset.getUserId() == null) issue(asset, collector, "STATUS_IN_USE_WITHOUT_USER", "HIGH", 97,
                "使用中资产缺少使用人", "补充使用人或修正资产状态", "资产状态为使用中但 userId 为空");
            if (status == AssetStatus.REPAIRING.getCode() && !activeRepair) issue(asset, collector, "STATUS_REPAIR_WITHOUT_ORDER", "HIGH", 96,
                "维修中资产没有进行中的维修单", "核对维修受理状态和资产状态", "资产状态为维修中但没有待受理或维修中的维修单");
            if (status != AssetStatus.REPAIRING.getCode() && activeRepair) issue(asset, collector, "STATUS_NOT_REPAIR_WITH_ORDER", "HIGH", 96,
                "存在进行中的维修单但资产状态不是维修中", "核对维修单和资产状态流转", "存在待受理或维修中的维修单");
            if (status == AssetStatus.RETURNING.getCode() && !pendingReturn) issue(asset, collector, "STATUS_RETURN_WITHOUT_ORDER", "HIGH", 96,
                "归还中资产没有待确认归还单", "核对归还确认状态和资产状态", "资产状态为归还中但没有待确认归还单");
            if (status != AssetStatus.RETURNING.getCode() && pendingReturn) issue(asset, collector, "STATUS_NOT_RETURN_WITH_ORDER", "HIGH", 96,
                "存在待确认归还单但资产状态不是归还中", "核对归还单和资产状态流转", "存在待确认归还单");
            if (status == AssetStatus.SCRAPPED.getCode() && !disposedScrap) issue(asset, collector, "STATUS_SCRAPPED_WITHOUT_DISPOSAL", "HIGH", 96,
                "已报废资产没有已处置报废单", "按现有报废处置链路核对资产和报废单", "资产状态为已报废但没有已处置报废单");
            if (status != AssetStatus.SCRAPPED.getCode() && disposedScrap) issue(asset, collector, "STATUS_NOT_SCRAPPED_AFTER_DISPOSAL", "HIGH", 96,
                "报废单已处置但资产状态不是已报废", "核对报废处置结果和资产状态", "存在已处置报废单但资产状态不是已报废");
            if (status == AssetStatus.SCRAPPED.getCode() && asset.getUserId() != null) issue(asset, collector, "STATUS_WITH_ACTIVE_USER", "HIGH", 95,
                "已报废资产仍关联使用人", "核对报废处置后的资产使用关系", "已报废资产仍有 userId 关联");
            if (confirmedReturn && status == AssetStatus.RETURNING.getCode()) issue(asset, collector, "STATUS_RETURN_CONFIRMED_STILL_RETURNING", "HIGH", 95,
                "归还单已确认但资产仍为归还中", "核对归还确认后的资产状态更新", "存在已确认归还单但资产状态仍为归还中");
        }
    }

    private void checkDuplicates(List<AssetVO> assets, IssueCollector collector) {
        Map<String, List<AssetVO>> groups = assets.stream()
            .filter(asset -> StringUtils.hasText(asset.getAssetName()))
            .collect(Collectors.groupingBy(this::duplicateKey, LinkedHashMap::new, Collectors.toList()));
        groups.values().stream().filter(group -> group.size() > 1)
            .sorted(Comparator.comparing(group -> group.get(0).getAssetId()))
            .forEach(group -> {
                List<Long> ids = group.stream().map(AssetVO::getAssetId).sorted().toList();
                for (AssetVO asset : group) {
                    issue(asset, collector, "DUPLICATE_SUSPECTED", "MEDIUM", 88,
                        "存在字段组合高度相似的疑似重复资产", "人工核对实物、资产编码和采购凭证后决定是否合并或保留", "疑似重复资产 ID：" + ids);
                }
            });
    }

    private String duplicateKey(AssetVO asset) {
        return String.join("|", normalize(asset.getAssetName()), normalize(asset.getBrand()), normalize(asset.getModel()),
            normalize(asset.getSpec()), String.valueOf(asset.getCategoryId()), String.valueOf(asset.getPurchaseDate()));
    }

    private void issue(AssetVO asset, IssueCollector collector, String code, String severity, int confidence,
                       String summary, String action, String conclusion) {
        String safeSummary = safe(summary);
        String safeConclusion = safe(conclusion);
        String sourceId = String.valueOf(asset.getAssetId());
        AiEvidence evidence = new AiEvidence("DATA_QUALITY_RULE", "asset", sourceId, code, safeSummary, safeConclusion);
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("issueCode", code);
        item.put("severity", severity);
        item.put("assetId", asset.getAssetId());
        item.put("assetCode", safe(asset.getAssetCode()));
        item.put("confidence", confidence);
        item.put("evidence", List.of(evidence));
        item.put("risk", safeSummary);
        item.put("suggestedAction", safe(action));
        collector.add(item, evidence, code, severity);
    }

    private int confidence(int assetCount, int issueCount, boolean truncated) {
        if (truncated) return 60;
        if (assetCount == 0) return 70;
        if (issueCount == 0) return 98;
        return Math.max(50, 96 - Math.min(40, issueCount * 2));
    }

    private boolean validAssetStatus(Integer status) {
        return status != null && (status == 1 || status == 2 || status == 3 || status == 4 || status == 5);
    }

    private boolean negative(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) < 0;
    }

    private List<Long> assetIds(List<AssetVO> assets) {
        return assets.stream().map(AssetVO::getAssetId).filter(value -> value != null).distinct().toList();
    }

    private <T> Map<Long, T> byId(List<T> values, Function<T, Long> idGetter) {
        if (values == null) return Map.of();
        return values.stream().filter(value -> idGetter.apply(value) != null)
            .collect(Collectors.toMap(idGetter, Function.identity(), (left, right) -> left, HashMap::new));
    }

    private String text(Map<String, Object> input, String key) {
        Object value = input == null ? null : input.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private Long longValue(Map<String, Object> input, String key) {
        String value = text(input, key);
        return StringUtils.hasText(value) ? Long.valueOf(value) : null;
    }

    private Integer intValue(Map<String, Object> input, String key) {
        String value = text(input, key);
        return StringUtils.hasText(value) ? Integer.valueOf(value) : null;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    private String safe(String value) {
        String sanitized = sanitizer.sanitizeText(value);
        if (sanitized == null || sanitized.length() <= 500) return sanitized;
        return sanitized.substring(0, 500);
    }

    private static final class IssueCollector {
        private final List<Map<String, Object>> issues = new ArrayList<>();
        private final List<AiEvidence> evidence = new ArrayList<>();
        private final Map<String, Integer> ruleSummary = new LinkedHashMap<>();
        private final Set<String> severities = new LinkedHashSet<>();
        private int detectedCount;
        private boolean truncated;

        private void add(Map<String, Object> issue, AiEvidence item, String ruleCode, String severity) {
            detectedCount++;
            ruleSummary.merge(ruleCode, 1, Integer::sum);
            severities.add(severity);
            if (issues.size() >= MAX_ISSUES) {
                truncated = true;
                return;
            }
            issues.add(issue);
            evidence.add(item);
        }

        private boolean hasSeverity(String severity) {
            return severities.contains(severity);
        }

        private boolean hasRulePrefix(String prefix) {
            return ruleSummary.keySet().stream().anyMatch(code -> code.startsWith(prefix));
        }

        private Map<String, Integer> ruleSummary() {
            return java.util.Collections.unmodifiableMap(new LinkedHashMap<>(ruleSummary));
        }
    }
}
