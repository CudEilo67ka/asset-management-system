package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.asset.AssetRepairAcceptDTO;
import com.asset.dto.asset.AssetRepairCompleteDTO;
import com.asset.dto.asset.AssetRepairCreateDTO;
import com.asset.dto.asset.AssetRepairQueryDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetRepair;
import com.asset.common.port.DirectoryUser;
import com.asset.common.port.DirectoryPort;
import com.asset.mapper.asset.AssetRepairMapper;
import com.asset.service.asset.AssetService;
import com.asset.service.asset.AssetRepairService;
import com.asset.util.NoGenerator;
import com.asset.util.SecurityUtils;
import com.asset.vo.asset.AssetRepairVO;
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
public class AssetRepairServiceImpl extends ServiceImpl<AssetRepairMapper, AssetRepair> implements AssetRepairService {
    private static final int STATUS_PENDING = 1;
    private static final int STATUS_REPAIRING = 2;
    private static final int STATUS_COMPLETED = 3;

    private final AssetService assetService;
    private final DirectoryPort directoryPort;


    @Override
    public PageResult<AssetRepairVO> pageRepairs(AssetRepairQueryDTO query) {
        return pageResult(query);
    }

    @Override
    public PageResult<AssetRepairVO> pageMyRepairs(AssetRepairQueryDTO query) {
        query.setUserId(SecurityUtils.currentUserId());
        return pageResult(query);
    }

    @Override
    public AssetRepairVO getRepairDetail(Long id) {
        return toVO(requireRepair(id));
    }

    @Override
    public List<AssetRepair> listRepairHistoryByAssetIds(List<Long> assetIds) {
        if (assetIds == null || assetIds.isEmpty()) {
            return List.of();
        }
        return list(new LambdaQueryWrapper<AssetRepair>()
            .in(AssetRepair::getAssetId, assetIds)
            .orderByDesc(AssetRepair::getCreateTime));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createRepair(AssetRepairCreateDTO dto) {
        Asset asset = assetService.requireAsset(dto.getAssetId());
        Long userId = SecurityUtils.currentUserId();
        if (!userId.equals(asset.getUserId())) {
            throw new BusinessException(403, "无权报修该资产");
        }
        if (asset.getStatus() != AssetService.STATUS_IN_USE) {
            throw new BusinessException("仅使用中资产可报修");
        }
        AssetRepair repair = new AssetRepair();
        repair.setRepairNo(NoGenerator.next("RP"));
        repair.setAssetId(dto.getAssetId());
        repair.setUserId(userId);
        repair.setFaultDesc(dto.getFaultDesc());
        repair.setFaultImages(dto.getFaultImages());
        repair.setStatus(STATUS_PENDING);
        save(repair);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void acceptRepair(Long id, AssetRepairAcceptDTO dto) {
        AssetRepair repair = requireRepair(id);
        if (repair.getStatus() != STATUS_PENDING) {
            throw new BusinessException("仅待受理维修可受理");
        }
        Asset asset = assetService.requireAsset(repair.getAssetId());
        if (asset.getStatus() != AssetService.STATUS_IN_USE) {
            throw new BusinessException("仅使用中资产可受理维修");
        }
        repair.setStatus(STATUS_REPAIRING);
        repair.setRepairUser(dto.getRepairUser());
        updateById(repair);
        asset.setStatus(AssetService.STATUS_REPAIRING);
        assetService.updateById(asset);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeRepair(Long id, AssetRepairCompleteDTO dto) {
        AssetRepair repair = requireRepair(id);
        if (repair.getStatus() != STATUS_REPAIRING) {
            throw new BusinessException("仅维修中工单可完成");
        }
        repair.setStatus(STATUS_COMPLETED);
        repair.setRepairUser(dto.getRepairUser());
        repair.setRepairDesc(dto.getRepairDesc());
        repair.setRepairCost(dto.getRepairCost());
        repair.setCompleteTime(LocalDateTime.now());
        updateById(repair);
        Asset asset = assetService.requireAsset(repair.getAssetId());
        if (asset.getStatus() != AssetService.STATUS_REPAIRING) {
            throw new BusinessException("仅维修中资产可完成维修");
        }
        asset.setStatus(AssetService.STATUS_IN_USE);
        assetService.updateById(asset);
    }

    private AssetRepair requireRepair(Long id) {
        AssetRepair repair = getById(id);
        if (repair == null) {
            throw new BusinessException(404, "维修工单不存在");
        }
        return repair;
    }

    private PageResult<AssetRepairVO> pageResult(AssetRepairQueryDTO query) {
        String keyword = query.getKeyword();
        List<Long> assetIds = assetIdsByKeyword(keyword);
        Page<AssetRepair> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), new LambdaQueryWrapper<AssetRepair>()
            .and(StringUtils.hasText(keyword), wrapper -> {
                wrapper.like(AssetRepair::getRepairNo, keyword)
                    .or()
                    .like(AssetRepair::getRepairUser, keyword);
                if (!assetIds.isEmpty()) {
                    wrapper.or().in(AssetRepair::getAssetId, assetIds);
                }
            })
            .like(StringUtils.hasText(query.getRepairNo()), AssetRepair::getRepairNo, query.getRepairNo())
            .eq(query.getAssetId() != null, AssetRepair::getAssetId, query.getAssetId())
            .eq(query.getUserId() != null, AssetRepair::getUserId, query.getUserId())
            .eq(query.getStatus() != null, AssetRepair::getStatus, query.getStatus())
            .orderByDesc(AssetRepair::getCreateTime));
        List<AssetRepairVO> records = page.getRecords().stream().map(this::toVO).toList();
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

    private AssetRepairVO toVO(AssetRepair repair) {
        AssetRepairVO vo = new AssetRepairVO();
        BeanUtils.copyProperties(repair, vo);
        Asset asset = assetService.getById(repair.getAssetId());
        if (asset != null) {
            vo.setAssetName(asset.getAssetName());
            vo.setAssetCode(asset.getAssetCode());
        }
        DirectoryUser user = directoryPort.findUser(repair.getUserId());
        vo.setUserName(user == null ? null : user.realName());
        return vo;
    }

    private int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int size(Integer size) {
        return size == null || size < 1 ? 10 : size;
    }
}
