package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.asset.AssetCheckPlanCreateDTO;
import com.asset.dto.asset.AssetCheckPlanQueryDTO;
import com.asset.dto.asset.AssetCheckResultDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetCategory;
import com.asset.entity.asset.AssetCheckPlan;
import com.asset.entity.asset.AssetCheckResult;
import com.asset.common.port.DirectoryDepartment;
import com.asset.common.port.DirectoryPort;
import com.asset.common.port.DirectoryUser;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.asset.AssetCheckPlanMapper;
import com.asset.mapper.asset.AssetCheckResultMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.service.asset.AssetService;
import com.asset.service.asset.AssetCheckPlanService;
import com.asset.util.SecurityUtils;
import com.asset.vo.asset.AssetCheckPlanVO;
import com.asset.vo.asset.AssetCheckResultVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AssetCheckPlanServiceImpl extends ServiceImpl<AssetCheckPlanMapper, AssetCheckPlan> implements AssetCheckPlanService {
    private static final int STATUS_RUNNING = 1;
    private static final int STATUS_COMPLETED = 2;
    private static final int CHECK_PROFIT = 2;
    private static final int CHECK_LOSS = 3;

    private final AssetMapper assetMapper;
    private final AssetCheckResultMapper resultMapper;
    private final AssetCategoryMapper categoryMapper;
    private final DirectoryPort directoryPort;


    @Override
    public PageResult<AssetCheckPlanVO> pagePlans(AssetCheckPlanQueryDTO query) {
        Page<AssetCheckPlan> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), wrapper(query));
        List<AssetCheckPlanVO> records = page.getRecords().stream().map(this::toPlanVO).toList();
        return new PageResult<>(records, page.getTotal(), page(query.getPage()), size(query.getPageSize()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createPlan(AssetCheckPlanCreateDTO dto) {
        if (dto.getPlanType() == 2 && dto.getCategoryId() == null) {
            throw new BusinessException("分类盘点必须选择分类");
        }
        if (dto.getPlanType() == 3 && dto.getDeptId() == null) {
            throw new BusinessException("部门盘点必须选择部门");
        }
        AssetCheckPlan plan = new AssetCheckPlan();
        BeanUtils.copyProperties(dto, plan);
        plan.setStatus(STATUS_RUNNING);
        plan.setTotalCount(countAssets(dto));
        plan.setCheckedCount(0);
        plan.setProfitCount(0);
        plan.setLossCount(0);
        plan.setCreateUserId(SecurityUtils.currentUserId());
        save(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitResult(Long planId, AssetCheckResultDTO dto) {
        AssetCheckPlan plan = requirePlan(planId);
        if (plan.getStatus() != STATUS_RUNNING) {
            throw new BusinessException("仅进行中计划可录入结果");
        }
        if (assetMapper.selectById(dto.getAssetId()) == null) {
            throw new BusinessException(404, "资产不存在");
        }
        AssetCheckResult result = resultMapper.selectOne(new LambdaQueryWrapper<AssetCheckResult>()
            .eq(AssetCheckResult::getPlanId, planId)
            .eq(AssetCheckResult::getAssetId, dto.getAssetId()));
        if (result == null) {
            result = new AssetCheckResult();
            result.setPlanId(planId);
            result.setAssetId(dto.getAssetId());
            result.setCheckUserId(SecurityUtils.currentUserId());
            result.setCheckTime(LocalDateTime.now());
            result.setCheckStatus(dto.getCheckStatus());
            result.setRemark(dto.getRemark());
            resultMapper.insert(result);
        } else {
            result.setCheckUserId(SecurityUtils.currentUserId());
            result.setCheckTime(LocalDateTime.now());
            result.setCheckStatus(dto.getCheckStatus());
            result.setRemark(dto.getRemark());
            resultMapper.updateById(result);
        }
        refreshCounts(planId);
    }

    @Override
    public PageResult<AssetCheckResultVO> listResults(Long planId, Integer page, Integer pageSize) {
        requirePlan(planId);
        int current = page(page);
        int size = size(pageSize);
        Page<AssetCheckResult> data = resultMapper.selectPage(new Page<>(current, size),
            new LambdaQueryWrapper<AssetCheckResult>().eq(AssetCheckResult::getPlanId, planId).orderByDesc(AssetCheckResult::getCheckTime));
        List<AssetCheckResultVO> records = data.getRecords().stream().map(this::toResultVO).toList();
        return new PageResult<>(records, data.getTotal(), current, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completePlan(Long planId) {
        AssetCheckPlan plan = requirePlan(planId);
        if (plan.getStatus() != STATUS_RUNNING) {
            throw new BusinessException("仅进行中计划可完成");
        }
        plan.setStatus(STATUS_COMPLETED);
        updateById(plan);
    }

    private LambdaQueryWrapper<AssetCheckPlan> wrapper(AssetCheckPlanQueryDTO query) {
        String keyword = query.getKeyword();
        return new LambdaQueryWrapper<AssetCheckPlan>()
            .and(StringUtils.hasText(keyword), wrapper -> wrapper
                .like(AssetCheckPlan::getPlanName, keyword)
                .or()
                .like(AssetCheckPlan::getCheckUserIds, keyword))
            .like(StringUtils.hasText(query.getPlanName()), AssetCheckPlan::getPlanName, query.getPlanName())
            .eq(query.getPlanType() != null, AssetCheckPlan::getPlanType, query.getPlanType())
            .eq(query.getStatus() != null, AssetCheckPlan::getStatus, query.getStatus())
            .orderByDesc(AssetCheckPlan::getCreateTime);
    }

    private int countAssets(AssetCheckPlanCreateDTO dto) {
        return Math.toIntExact(assetMapper.selectCount(new LambdaQueryWrapper<Asset>()
            .eq(dto.getPlanType() == 2, Asset::getCategoryId, dto.getCategoryId())
            .eq(dto.getPlanType() == 3, Asset::getDeptId, dto.getDeptId())));
    }

    private void refreshCounts(Long planId) {
        AssetCheckPlan plan = requirePlan(planId);
        List<AssetCheckResult> results = resultMapper.selectList(new LambdaQueryWrapper<AssetCheckResult>().eq(AssetCheckResult::getPlanId, planId));
        plan.setCheckedCount(results.size());
        plan.setProfitCount((int) results.stream().filter(result -> result.getCheckStatus() == CHECK_PROFIT).count());
        plan.setLossCount((int) results.stream().filter(result -> result.getCheckStatus() == CHECK_LOSS).count());
        updateById(plan);
    }

    private AssetCheckPlan requirePlan(Long planId) {
        AssetCheckPlan plan = getById(planId);
        if (plan == null) {
            throw new BusinessException(404, "盘点计划不存在");
        }
        return plan;
    }

    private AssetCheckPlanVO toPlanVO(AssetCheckPlan plan) {
        AssetCheckPlanVO vo = new AssetCheckPlanVO();
        BeanUtils.copyProperties(plan, vo);
        if (plan.getCategoryId() != null) {
            AssetCategory category = categoryMapper.selectById(plan.getCategoryId());
            vo.setCategoryName(category == null ? null : category.getCategoryName());
        }
        if (plan.getDeptId() != null) {
            DirectoryDepartment dept = directoryPort.findDepartment(plan.getDeptId());
            vo.setDeptName(dept == null ? null : dept.deptName());
        }
        DirectoryUser user = directoryPort.findUser(plan.getCreateUserId());
        vo.setCreateUserName(user == null ? null : user.realName());
        return vo;
    }

    private AssetCheckResultVO toResultVO(AssetCheckResult result) {
        AssetCheckResultVO vo = new AssetCheckResultVO();
        BeanUtils.copyProperties(result, vo);
        Asset asset = assetMapper.selectById(result.getAssetId());
        if (asset != null) {
            vo.setAssetName(asset.getAssetName());
            vo.setAssetCode(asset.getAssetCode());
        }
        DirectoryUser user = directoryPort.findUser(result.getCheckUserId());
        vo.setCheckUserName(user == null ? null : user.realName());
        return vo;
    }

    private int page(Integer page) { return page == null || page < 1 ? 1 : page; }

    private int size(Integer size) { return size == null || size < 1 ? 10 : size; }
}
