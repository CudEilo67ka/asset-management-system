package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.asset.AssetApplyApproveDTO;
import com.asset.dto.asset.AssetApplyCreateDTO;
import com.asset.dto.asset.AssetApplyQueryDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetApply;
import com.asset.entity.asset.AssetApplyItem;
import com.asset.entity.asset.AssetCategory;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysUser;
import com.asset.mapper.asset.AssetApplyMapper;
import com.asset.mapper.asset.AssetApplyItemMapper;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetEventService;
import com.asset.util.NoGenerator;
import com.asset.util.SecurityUtils;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.infra.redis.RedisCoordinator;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashSet;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AssetApplyServiceImpl extends ServiceImpl<AssetApplyMapper, AssetApply> implements AssetApplyService {
    private static final int STATUS_PENDING = 1;
    private static final int STATUS_ASSIGNED = 2;
    private static final int STATUS_REJECTED = 3;
    private static final int STATUS_CANCELLED = 4;

    private final AssetServiceImpl assetService;
    private final AssetApplyItemMapper applyItemMapper;
    private final RedisCoordinator redisCoordinator;
    private final AssetEventService assetEventService;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final AssetCategoryMapper categoryMapper;

    @Override
    public PageResult<AssetApplyVO> pageApplies(AssetApplyQueryDTO query) {
        return pageResult(query);
    }

    @Override
    public PageResult<AssetApplyVO> pageMyApplies(AssetApplyQueryDTO query) {
        query.setUserId(SecurityUtils.currentUserId());
        return pageResult(query);
    }

    @Override
    public AssetApplyVO getApplyDetail(Long id) {
        return toVO(requireApply(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createApply(AssetApplyCreateDTO dto) {
        Long userId = SecurityUtils.currentUserId();
        SysUser user = userMapper.selectById(userId);
        AssetApply apply = new AssetApply();
        apply.setApplyNo(NoGenerator.next("AP"));
        apply.setUserId(userId);
        apply.setDeptId(user == null ? null : user.getDeptId());
        apply.setCategoryId(dto.getCategoryId());
        apply.setApplyCount(dto.getApplyCount() == null || dto.getApplyCount() < 1 ? 1 : dto.getApplyCount());
        apply.setReason(dto.getReason());
        apply.setStatus(STATUS_PENDING);
        apply.setVersion(0);
        save(apply);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveApply(Long id, AssetApplyApproveDTO dto) {
        redisCoordinator.withRequiredLock("lock:asset-apply:" + id, Duration.ofSeconds(30), () -> {
            approveTransactional(id, dto);
            return null;
        });
    }

    protected void approveTransactional(Long id, AssetApplyApproveDTO dto) {
        AssetApply apply = requireApply(id);
        if (apply.getStatus() != STATUS_PENDING) throw new BusinessException("仅待审批申领可审批");
        if (dto.getStatus() == STATUS_ASSIGNED) {
            List<Long> assetIds = new java.util.ArrayList<>(new LinkedHashSet<>(dto.resolvedAssetIds()));
            if (assetIds.size() != apply.getApplyCount()) throw new BusinessException("分配资产数量必须等于申领数量");
            List<Asset> assets = assetService.listByIds(assetIds);
            if (assets.size() != assetIds.size()) throw new BusinessException("部分资产不存在");
            for (Asset asset : assets) {
                if (asset.getStatus() != AssetServiceImpl.STATUS_IN_STOCK) throw new BusinessException("仅在库资产可分配");
                if (apply.getCategoryId() != null && !apply.getCategoryId().equals(asset.getCategoryId())) {
                    throw new BusinessException("分配资产分类与申领分类不一致");
                }
            }
            for (Asset asset : assets) {
                asset.setUserId(apply.getUserId());
                asset.setDeptId(apply.getDeptId());
                asset.setStatus(AssetServiceImpl.STATUS_IN_USE);
                if (!assetService.updateById(asset)) throw new BusinessException(409, "资产状态已变化，请重新审批");
                assetEventService.recordStatusChange(asset.getAssetId(), "apply.asset-assigned", "asset_apply",
                    apply.getApplyId(), AssetServiceImpl.STATUS_IN_STOCK, AssetServiceImpl.STATUS_IN_USE,
                    java.util.Map.of("applyId", apply.getApplyId(), "userId", apply.getUserId()));
                AssetApplyItem item = new AssetApplyItem();
                item.setApplyId(apply.getApplyId());
                item.setAssetId(asset.getAssetId());
                applyItemMapper.insert(item);
            }
            apply.setStatus(STATUS_ASSIGNED);
            apply.setAssetId(assetIds.get(0));
        } else if (dto.getStatus() == STATUS_REJECTED) {
            apply.setStatus(STATUS_REJECTED);
        } else {
            throw new BusinessException("审批状态不允许");
        }
        apply.setApproveUserId(SecurityUtils.currentUserId());
        apply.setApproveTime(LocalDateTime.now());
        apply.setApproveComment(dto.getApproveComment());
        if (!updateById(apply)) throw new BusinessException(409, "申领状态已变化，请刷新后重试");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelApply(Long id) {
        AssetApply apply = requireApply(id);
        if (!SecurityUtils.currentUserId().equals(apply.getUserId())) {
            throw new BusinessException(403, "无权撤销该申领");
        }
        if (apply.getStatus() != STATUS_PENDING) {
            throw new BusinessException("仅待审批申领可撤销");
        }
        apply.setStatus(STATUS_CANCELLED);
        updateById(apply);
    }

    private AssetApply requireApply(Long id) {
        AssetApply apply = getById(id);
        if (apply == null) {
            throw new BusinessException(404, "申领单不存在");
        }
        return apply;
    }

    private PageResult<AssetApplyVO> pageResult(AssetApplyQueryDTO query) {
        String keyword = query.getKeyword();
        List<Long> assetIds = assetIdsByKeyword(keyword);
        List<Long> itemApplyIds = applyIdsByAssetIds(assetIds);
        List<Long> categoryIds = categoryIdsByKeyword(keyword);
        List<Long> userIds = userIdsByKeyword(keyword);
        Page<AssetApply> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), new LambdaQueryWrapper<AssetApply>()
            .and(StringUtils.hasText(keyword), wrapper -> {
                wrapper.like(AssetApply::getApplyNo, keyword);
                if (!assetIds.isEmpty()) {
                    wrapper.or().in(AssetApply::getAssetId, assetIds);
                }
                if (!itemApplyIds.isEmpty()) {
                    wrapper.or().in(AssetApply::getApplyId, itemApplyIds);
                }
                if (!categoryIds.isEmpty()) {
                    wrapper.or().in(AssetApply::getCategoryId, categoryIds);
                }
                if (!userIds.isEmpty()) {
                    wrapper.or().in(AssetApply::getUserId, userIds);
                }
            })
            .like(StringUtils.hasText(query.getApplyNo()), AssetApply::getApplyNo, query.getApplyNo())
            .eq(query.getUserId() != null, AssetApply::getUserId, query.getUserId())
            .eq(query.getStatus() != null, AssetApply::getStatus, query.getStatus())
            .orderByDesc(AssetApply::getCreateTime));
        List<AssetApplyVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, page.getTotal(), page(query.getPage()), size(query.getPageSize()));
    }

    private List<Long> assetIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        return assetService.list(new LambdaQueryWrapper<Asset>()
                .like(Asset::getAssetCode, keyword)
                .or()
                .like(Asset::getAssetName, keyword)
                .or()
                .like(Asset::getBrand, keyword)
                .or()
                .like(Asset::getModel, keyword))
            .stream()
            .map(Asset::getAssetId)
            .toList();
    }

    private List<Long> applyIdsByAssetIds(List<Long> assetIds) {
        if (assetIds.isEmpty()) {
            return List.of();
        }
        return applyItemMapper.selectList(new LambdaQueryWrapper<AssetApplyItem>()
                .in(AssetApplyItem::getAssetId, assetIds))
            .stream()
            .map(AssetApplyItem::getApplyId)
            .distinct()
            .toList();
    }

    private List<Long> categoryIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        return categoryMapper.selectList(new LambdaQueryWrapper<AssetCategory>()
                .like(AssetCategory::getCategoryName, keyword)
                .or()
                .like(AssetCategory::getCategoryCode, keyword))
            .stream()
            .map(AssetCategory::getCategoryId)
            .toList();
    }

    private List<Long> userIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        return userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .like(SysUser::getUsername, keyword)
                .or()
                .like(SysUser::getRealName, keyword))
            .stream()
            .map(SysUser::getUserId)
            .toList();
    }

    private AssetApplyVO toVO(AssetApply apply) {
        AssetApplyVO vo = new AssetApplyVO();
        BeanUtils.copyProperties(apply, vo);
        SysUser user = userMapper.selectById(apply.getUserId());
        vo.setUserName(user == null ? null : user.getRealName());
        SysDept dept = deptMapper.selectById(apply.getDeptId());
        vo.setDeptName(dept == null ? null : dept.getDeptName());
        AssetCategory category = categoryMapper.selectById(apply.getCategoryId());
        vo.setCategoryName(category == null ? null : category.getCategoryName());
        if (apply.getAssetId() != null) {
            Asset asset = assetService.getById(apply.getAssetId());
            vo.setAssetName(asset == null ? null : asset.getAssetName());
        }
        List<AssetApplyItem> items = applyItemMapper.selectList(new LambdaQueryWrapper<AssetApplyItem>()
            .eq(AssetApplyItem::getApplyId, apply.getApplyId()).orderByAsc(AssetApplyItem::getItemId));
        if (!items.isEmpty()) {
            List<Asset> assets = assetService.listByIds(items.stream().map(AssetApplyItem::getAssetId).toList());
            java.util.Map<Long, Asset> assetMap = assets.stream().collect(java.util.stream.Collectors.toMap(Asset::getAssetId, value -> value));
            vo.setAssetIds(items.stream().map(AssetApplyItem::getAssetId).toList());
            vo.setAssetNames(items.stream().map(item -> assetMap.get(item.getAssetId()))
                .filter(java.util.Objects::nonNull).map(Asset::getAssetName).toList());
        } else if (apply.getAssetId() != null) {
            vo.setAssetIds(List.of(apply.getAssetId()));
            vo.setAssetNames(vo.getAssetName() == null ? List.of() : List.of(vo.getAssetName()));
        } else {
            vo.setAssetIds(List.of());
            vo.setAssetNames(List.of());
        }
        return vo;
    }

    private int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int size(Integer size) {
        return size == null || size < 1 ? 10 : size;
    }
}
