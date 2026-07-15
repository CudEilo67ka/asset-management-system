package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.asset.AssetReturnConfirmDTO;
import com.asset.dto.asset.AssetReturnCreateDTO;
import com.asset.dto.asset.AssetReturnQueryDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetReturn;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysUser;
import com.asset.mapper.asset.AssetMapper;
import com.asset.mapper.asset.AssetReturnMapper;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.asset.service.asset.AssetReturnService;
import com.asset.util.NoGenerator;
import com.asset.util.SecurityUtils;
import com.asset.vo.asset.AssetReturnVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Collections;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AssetReturnServiceImpl extends ServiceImpl<AssetReturnMapper, AssetReturn> implements AssetReturnService {
    private static final int STATUS_PENDING = 1;
    private static final int STATUS_CONFIRMED = 2;
    private static final int STATUS_REJECTED = 3;
    private static final int STATUS_CANCELLED = 4;

    private final AssetServiceImpl assetService;
    private final AssetMapper assetMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;

    @Override
    public PageResult<AssetReturnVO> pageReturns(AssetReturnQueryDTO query) {
        return pageResult(query);
    }

    @Override
    public PageResult<AssetReturnVO> pageMyReturns(AssetReturnQueryDTO query) {
        query.setUserId(SecurityUtils.currentUserId());
        return pageResult(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createReturn(Long assetId, AssetReturnCreateDTO dto) {
        Asset asset = assetService.requireAsset(assetId);
        Long userId = SecurityUtils.currentUserId();
        if (!userId.equals(asset.getUserId())) {
            throw new BusinessException(403, "无权归还该资产");
        }
        if (asset.getStatus() != AssetServiceImpl.STATUS_IN_USE) {
            throw new BusinessException("仅使用中资产可发起归还");
        }
        AssetReturn assetReturn = new AssetReturn();
        assetReturn.setReturnNo(NoGenerator.next("RT"));
        assetReturn.setAssetId(assetId);
        assetReturn.setUserId(userId);
        assetReturn.setDeptId(asset.getDeptId());
        assetReturn.setReason(dto.getReason());
        assetReturn.setStatus(STATUS_PENDING);
        save(assetReturn);
        asset.setStatus(AssetServiceImpl.STATUS_RETURNING);
        assetService.updateById(asset);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReturn(Long id, AssetReturnConfirmDTO dto) {
        AssetReturn assetReturn = requireReturn(id);
        if (assetReturn.getStatus() != STATUS_PENDING) {
            throw new BusinessException("仅待确认归还可确认");
        }
        Asset asset = assetService.requireAsset(assetReturn.getAssetId());
        assetReturn.setStatus(STATUS_CONFIRMED);
        assetReturn.setConfirmUserId(SecurityUtils.currentUserId());
        assetReturn.setConfirmTime(LocalDateTime.now());
        assetReturn.setConfirmComment(dto.getConfirmComment());
        updateById(assetReturn);
        if (!assetService.updateHolderAndStatus(asset.getAssetId(), asset.getVersion(), asset.getDeptId(), null,
            AssetServiceImpl.STATUS_IN_STOCK)) {
            throw new BusinessException(409, "资产状态已变化，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectReturn(Long id, AssetReturnConfirmDTO dto) {
        AssetReturn assetReturn = requireReturn(id);
        if (assetReturn.getStatus() != STATUS_PENDING) {
            throw new BusinessException("仅待确认归还可驳回");
        }
        Asset asset = assetService.requireAsset(assetReturn.getAssetId());
        assetReturn.setStatus(STATUS_REJECTED);
        assetReturn.setConfirmUserId(SecurityUtils.currentUserId());
        assetReturn.setConfirmTime(LocalDateTime.now());
        assetReturn.setConfirmComment(dto.getConfirmComment());
        updateById(assetReturn);
        asset.setStatus(AssetServiceImpl.STATUS_IN_USE);
        assetService.updateById(asset);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelReturn(Long id) {
        AssetReturn assetReturn = requireReturn(id);
        if (!SecurityUtils.currentUserId().equals(assetReturn.getUserId())) {
            throw new BusinessException(403, "无权撤销该归还");
        }
        if (assetReturn.getStatus() != STATUS_PENDING) {
            throw new BusinessException("仅待确认归还可撤销");
        }
        Asset asset = assetService.requireAsset(assetReturn.getAssetId());
        assetReturn.setStatus(STATUS_CANCELLED);
        updateById(assetReturn);
        asset.setStatus(AssetServiceImpl.STATUS_IN_USE);
        assetService.updateById(asset);
    }

    private AssetReturn requireReturn(Long id) {
        AssetReturn assetReturn = getById(id);
        if (assetReturn == null) {
            throw new BusinessException(404, "归还单不存在");
        }
        return assetReturn;
    }

    private PageResult<AssetReturnVO> pageResult(AssetReturnQueryDTO query) {
        String keyword = query.getKeyword();
        List<Long> keywordAssetIds = assetIdsByKeyword(keyword);
        List<Long> keywordUserIds = userIdsByKeyword(keyword);
        List<Long> assetIds = null;
        if (StringUtils.hasText(query.getAssetName())) {
            assetIds = assetMapper.selectList(new LambdaQueryWrapper<Asset>()
                    .like(Asset::getAssetName, query.getAssetName()))
                .stream()
                .map(Asset::getAssetId)
                .toList();
            if (assetIds.isEmpty()) {
                return new PageResult<>(Collections.emptyList(), 0L, page(query.getPage()), size(query.getPageSize()));
            }
        }
        Page<AssetReturn> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), new LambdaQueryWrapper<AssetReturn>()
            .and(StringUtils.hasText(keyword), wrapper -> {
                wrapper.like(AssetReturn::getReturnNo, keyword);
                if (!keywordAssetIds.isEmpty()) {
                    wrapper.or().in(AssetReturn::getAssetId, keywordAssetIds);
                }
                if (!keywordUserIds.isEmpty()) {
                    wrapper.or().in(AssetReturn::getUserId, keywordUserIds);
                }
            })
            .like(StringUtils.hasText(query.getReturnNo()), AssetReturn::getReturnNo, query.getReturnNo())
            .in(assetIds != null, AssetReturn::getAssetId, assetIds)
            .eq(query.getUserId() != null, AssetReturn::getUserId, query.getUserId())
            .eq(query.getStatus() != null, AssetReturn::getStatus, query.getStatus())
            .orderByDesc(AssetReturn::getCreateTime));
        List<AssetReturnVO> records = page.getRecords().stream()
            .map(this::toVO)
            .toList();
        return new PageResult<>(records, page.getTotal(), page(query.getPage()), size(query.getPageSize()));
    }

    private List<Long> assetIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        return assetMapper.selectList(new LambdaQueryWrapper<Asset>()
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

    private AssetReturnVO toVO(AssetReturn assetReturn) {
        AssetReturnVO vo = new AssetReturnVO();
        BeanUtils.copyProperties(assetReturn, vo);
        Asset asset = assetService.getById(assetReturn.getAssetId());
        if (asset != null) {
            vo.setAssetName(asset.getAssetName());
            vo.setAssetCode(asset.getAssetCode());
        }
        SysUser user = userMapper.selectById(assetReturn.getUserId());
        vo.setUserName(user == null ? null : user.getRealName());
        SysDept dept = deptMapper.selectById(assetReturn.getDeptId());
        vo.setDeptName(dept == null ? null : dept.getDeptName());
        return vo;
    }

    private int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int size(Integer size) {
        return size == null || size < 1 ? 10 : size;
    }
}
