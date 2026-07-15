package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.asset.AssetTransferApproveDTO;
import com.asset.dto.asset.AssetTransferCreateDTO;
import com.asset.dto.asset.AssetTransferQueryDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetTransfer;
import com.asset.entity.sys.SysDept;
import com.asset.entity.sys.SysUser;
import com.asset.mapper.asset.AssetTransferMapper;
import com.asset.mapper.sys.SysDeptMapper;
import com.asset.mapper.sys.SysUserMapper;
import com.asset.service.asset.AssetTransferService;
import com.asset.util.NoGenerator;
import com.asset.util.SecurityUtils;
import com.asset.vo.asset.AssetTransferVO;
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
public class AssetTransferServiceImpl extends ServiceImpl<AssetTransferMapper, AssetTransfer> implements AssetTransferService {
    private static final int STATUS_PENDING = 1;
    private static final int STATUS_APPROVED = 2;
    private static final int STATUS_REJECTED = 3;
    private static final int STATUS_EXECUTED = 4;

    private final AssetServiceImpl assetService;
    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;

    @Override
    public PageResult<AssetTransferVO> pageTransfers(AssetTransferQueryDTO query) {
        String keyword = query.getKeyword();
        List<Long> assetIds = assetIdsByKeyword(keyword);
        List<Long> deptIds = deptIdsByKeyword(keyword);
        List<Long> userIds = userIdsByKeyword(keyword);
        Page<AssetTransfer> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), new LambdaQueryWrapper<AssetTransfer>()
            .and(StringUtils.hasText(keyword), wrapper -> {
                wrapper.like(AssetTransfer::getTransferNo, keyword);
                if (!assetIds.isEmpty()) {
                    wrapper.or().in(AssetTransfer::getAssetId, assetIds);
                }
                if (!deptIds.isEmpty()) {
                    wrapper.or().in(AssetTransfer::getFromDeptId, deptIds)
                        .or().in(AssetTransfer::getToDeptId, deptIds);
                }
                if (!userIds.isEmpty()) {
                    wrapper.or().in(AssetTransfer::getFromUserId, userIds)
                        .or().in(AssetTransfer::getToUserId, userIds);
                }
            })
            .like(StringUtils.hasText(query.getTransferNo()), AssetTransfer::getTransferNo, query.getTransferNo())
            .eq(query.getAssetId() != null, AssetTransfer::getAssetId, query.getAssetId())
            .eq(query.getStatus() != null, AssetTransfer::getStatus, query.getStatus())
            .orderByDesc(AssetTransfer::getCreateTime));
        List<AssetTransferVO> records = page.getRecords().stream().map(this::toVO).toList();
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

    private List<Long> deptIdsByKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        return deptMapper.selectList(new LambdaQueryWrapper<SysDept>()
                .like(SysDept::getDeptName, keyword)
                .or()
                .like(SysDept::getDeptCode, keyword))
            .stream()
            .map(SysDept::getDeptId)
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createTransfer(AssetTransferCreateDTO dto) {
        Asset asset = assetService.requireAsset(dto.getAssetId());
        if (asset.getStatus() == AssetServiceImpl.STATUS_REPAIRING || asset.getStatus() == AssetServiceImpl.STATUS_RETURNING || asset.getStatus() == AssetServiceImpl.STATUS_SCRAPPED) {
            throw new BusinessException("当前资产状态不可调拨");
        }
        AssetTransfer transfer = new AssetTransfer();
        transfer.setTransferNo(NoGenerator.next("TF"));
        transfer.setAssetId(dto.getAssetId());
        transfer.setFromDeptId(asset.getDeptId());
        transfer.setFromUserId(asset.getUserId());
        transfer.setToDeptId(dto.getToDeptId());
        transfer.setToUserId(dto.getToUserId());
        transfer.setReason(dto.getReason());
        transfer.setStatus(STATUS_PENDING);
        transfer.setApplyUserId(SecurityUtils.currentUserId());
        save(transfer);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveTransfer(Long id, AssetTransferApproveDTO dto) {
        AssetTransfer transfer = requireTransfer(id);
        if (transfer.getStatus() != STATUS_PENDING) {
            throw new BusinessException("仅待审批调拨可审批");
        }
        transfer.setApproveUserId(SecurityUtils.currentUserId());
        transfer.setApproveTime(LocalDateTime.now());
        transfer.setApproveComment(dto.getApproveComment());
        if (dto.getStatus() == STATUS_APPROVED) {
            Asset asset = assetService.requireAsset(transfer.getAssetId());
            if (asset.getStatus() == AssetServiceImpl.STATUS_REPAIRING || asset.getStatus() == AssetServiceImpl.STATUS_RETURNING || asset.getStatus() == AssetServiceImpl.STATUS_SCRAPPED) {
                throw new BusinessException("当前资产状态不可执行调拨");
            }
            asset.setDeptId(transfer.getToDeptId());
            asset.setUserId(transfer.getToUserId());
            asset.setStatus(transfer.getToUserId() == null ? AssetServiceImpl.STATUS_IN_STOCK : AssetServiceImpl.STATUS_IN_USE);
            assetService.updateById(asset);
            transfer.setStatus(STATUS_EXECUTED);
            transfer.setExecuteTime(LocalDateTime.now());
        } else if (dto.getStatus() == STATUS_REJECTED) {
            transfer.setStatus(STATUS_REJECTED);
        } else {
            throw new BusinessException("审批状态不允许");
        }
        updateById(transfer);
    }

    private AssetTransfer requireTransfer(Long id) {
        AssetTransfer transfer = getById(id);
        if (transfer == null) {
            throw new BusinessException(404, "调拨单不存在");
        }
        return transfer;
    }

    private AssetTransferVO toVO(AssetTransfer transfer) {
        AssetTransferVO vo = new AssetTransferVO();
        BeanUtils.copyProperties(transfer, vo);
        Asset asset = assetService.getById(transfer.getAssetId());
        if (asset != null) {
            vo.setAssetName(asset.getAssetName());
            vo.setAssetCode(asset.getAssetCode());
        }
        fillDeptAndUser(vo, transfer);
        return vo;
    }

    private void fillDeptAndUser(AssetTransferVO vo, AssetTransfer transfer) {
        SysDept fromDept = deptMapper.selectById(transfer.getFromDeptId());
        vo.setFromDeptName(fromDept == null ? null : fromDept.getDeptName());
        SysDept toDept = deptMapper.selectById(transfer.getToDeptId());
        vo.setToDeptName(toDept == null ? null : toDept.getDeptName());
        SysUser fromUser = userMapper.selectById(transfer.getFromUserId());
        vo.setFromUserName(fromUser == null ? null : fromUser.getRealName());
        SysUser toUser = userMapper.selectById(transfer.getToUserId());
        vo.setToUserName(toUser == null ? null : toUser.getRealName());
    }

    private int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int size(Integer size) {
        return size == null || size < 1 ? 10 : size;
    }
}
