package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetCategory;
import com.asset.entity.asset.AssetDepreciation;
import com.asset.entity.asset.AssetRepair;
import com.asset.entity.asset.AssetScrap;
import com.asset.entity.asset.AssetTransfer;
import com.asset.common.port.DirectoryDepartment;
import com.asset.common.port.DirectoryPort;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.asset.AssetDepreciationMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.mapper.asset.AssetRepairMapper;
import com.asset.mapper.asset.AssetScrapMapper;
import com.asset.mapper.asset.AssetTransferMapper;
import com.asset.service.asset.AssetReportService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AssetReportServiceImpl implements AssetReportService {
    private final AssetMapper assetMapper;
    private final AssetCategoryMapper categoryMapper;
    private final DirectoryPort directoryPort;
    private final AssetDepreciationMapper depreciationMapper;
    private final AssetRepairMapper repairMapper;
    private final AssetTransferMapper transferMapper;
    private final AssetScrapMapper scrapMapper;

    @Override
    public Map<String, Object> overview() {
        List<Asset> assets = assetMapper.selectList(null);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalCount", assets.size());
        data.put("totalValue", assets.stream().map(this::valueOf).reduce(BigDecimal.ZERO, BigDecimal::add));
        data.put("statusDistribution", statusDistribution(assets));
        data.put("categoryDistribution", category().getRecords());
        return data;
    }

    @Override
    public PageResult<Map<String, Object>> category() {
        List<Asset> assets = assetMapper.selectList(null);
        Map<Long, AssetCategory> categories = new HashMap<>();
        categoryMapper.selectList(null).forEach(category -> categories.put(category.getCategoryId(), category));
        Map<Long, List<Asset>> groups = new LinkedHashMap<>();
        for (Asset asset : assets) {
            groups.computeIfAbsent(asset.getCategoryId(), key -> new ArrayList<>()).add(asset);
        }
        List<Map<String, Object>> records = groups.entrySet().stream().map(entry -> {
            Map<String, Object> row = new LinkedHashMap<>();
            AssetCategory category = categories.get(entry.getKey());
            row.put("categoryId", entry.getKey());
            row.put("categoryName", category == null ? "未分类" : category.getCategoryName());
            row.put("count", entry.getValue().size());
            row.put("value", entry.getValue().stream().map(this::valueOf).reduce(BigDecimal.ZERO, BigDecimal::add));
            return row;
        }).toList();
        return new PageResult<>(records, (long) records.size(), 1, records.size());
    }

    @Override
    public PageResult<Map<String, Object>> dept() {
        List<Asset> assets = assetMapper.selectList(null);
        Map<Long, DirectoryDepartment> depts = new HashMap<>();
        directoryPort.findAllDepartments().forEach(dept -> depts.put(dept.deptId(), dept));
        Map<Long, List<Asset>> groups = new LinkedHashMap<>();
        for (Asset asset : assets) {
            groups.computeIfAbsent(asset.getDeptId(), key -> new ArrayList<>()).add(asset);
        }
        List<Map<String, Object>> records = groups.entrySet().stream().map(entry -> {
            Map<String, Object> row = new LinkedHashMap<>();
            DirectoryDepartment dept = depts.get(entry.getKey());
            row.put("deptId", entry.getKey());
            row.put("deptName", dept == null ? "未分配部门" : dept.deptName());
            row.put("count", entry.getValue().size());
            row.put("value", entry.getValue().stream().map(this::valueOf).reduce(BigDecimal.ZERO, BigDecimal::add));
            return row;
        }).toList();
        return new PageResult<>(records, (long) records.size(), 1, records.size());
    }

    @Override
    public PageResult<Map<String, Object>> changes(String startDate, String endDate) {
        if (!StringUtils.hasText(startDate) || !StringUtils.hasText(endDate)) {
            throw new BusinessException(400, "开始日期和结束日期不能为空");
        }
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);
        List<Map<String, Object>> records = new ArrayList<>();
        records.add(changeRow("新增资产", assetMapper.selectCount(new LambdaQueryWrapper<Asset>().between(Asset::getCreateTime, start.atStartOfDay(), end.plusDays(1).atStartOfDay()))));
        records.add(changeRow("资产调拨", transferMapper.selectCount(new LambdaQueryWrapper<AssetTransfer>().between(AssetTransfer::getCreateTime, start.atStartOfDay(), end.plusDays(1).atStartOfDay()))));
        records.add(changeRow("资产报废", scrapMapper.selectCount(new LambdaQueryWrapper<AssetScrap>().between(AssetScrap::getCreateTime, start.atStartOfDay(), end.plusDays(1).atStartOfDay()))));
        return new PageResult<>(records, (long) records.size(), 1, records.size());
    }

    @Override
    public PageResult<Map<String, Object>> depreciation() {
        List<AssetDepreciation> rows = depreciationMapper.selectList(new LambdaQueryWrapper<AssetDepreciation>().orderByDesc(AssetDepreciation::getPeriod));
        Map<String, List<AssetDepreciation>> groups = new LinkedHashMap<>();
        for (AssetDepreciation row : rows) {
            groups.computeIfAbsent(row.getPeriod(), key -> new ArrayList<>()).add(row);
        }
        List<Map<String, Object>> records = groups.entrySet().stream().map(entry -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("period", entry.getKey());
            row.put("count", entry.getValue().size());
            row.put("depreciationAmount", entry.getValue().stream().map(AssetDepreciation::getDepreciationAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
            row.put("accumulatedDepreciation", entry.getValue().stream().map(AssetDepreciation::getAccumulatedDepreciation).reduce(BigDecimal.ZERO, BigDecimal::add));
            row.put("netValue", entry.getValue().stream().map(AssetDepreciation::getNetValue).reduce(BigDecimal.ZERO, BigDecimal::add));
            return row;
        }).toList();
        return new PageResult<>(records, (long) records.size(), 1, records.size());
    }

    @Override
    public PageResult<Map<String, Object>> repair() {
        List<AssetRepair> repairs = repairMapper.selectList(null);
        Map<Integer, List<AssetRepair>> groups = new LinkedHashMap<>();
        for (AssetRepair repair : repairs) {
            groups.computeIfAbsent(repair.getStatus(), key -> new ArrayList<>()).add(repair);
        }
        List<Map<String, Object>> records = groups.entrySet().stream().map(entry -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("status", entry.getKey());
            row.put("statusName", repairStatusName(entry.getKey()));
            row.put("count", entry.getValue().size());
            row.put("repairCost", entry.getValue().stream().map(repair -> repair.getRepairCost() == null ? BigDecimal.ZERO : repair.getRepairCost()).reduce(BigDecimal.ZERO, BigDecimal::add));
            return row;
        }).toList();
        return new PageResult<>(records, (long) records.size(), 1, records.size());
    }

    private List<Map<String, Object>> statusDistribution(List<Asset> assets) {
        Map<Integer, Long> counts = new LinkedHashMap<>();
        assets.forEach(asset -> counts.merge(asset.getStatus(), 1L, Long::sum));
        return counts.entrySet().stream().map(entry -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("status", entry.getKey());
            row.put("statusName", assetStatusName(entry.getKey()));
            row.put("count", entry.getValue());
            return row;
        }).toList();
    }

    private Map<String, Object> changeRow(String type, Long count) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("changeType", type);
        row.put("count", count);
        return row;
    }

    private BigDecimal valueOf(Asset asset) {
        if (asset.getTotalPrice() != null) {
            return asset.getTotalPrice();
        }
        return asset.getOriginalValue() == null ? BigDecimal.ZERO : asset.getOriginalValue();
    }

    private String assetStatusName(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 1 -> "在库";
            case 2 -> "使用中";
            case 3 -> "维修中";
            case 4 -> "已报废";
            case 5 -> "归还中";
            default -> "未知";
        };
    }

    private String repairStatusName(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 1 -> "待受理";
            case 2 -> "维修中";
            case 3 -> "已完成";
            case 4 -> "已关闭";
            default -> "未知";
        };
    }
}
