package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.asset.AssetScrapApproveDTO;
import com.asset.dto.asset.AssetScrapCreateDTO;
import com.asset.dto.asset.AssetScrapDisposeDTO;
import com.asset.dto.asset.AssetScrapQueryDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetScrap;
import com.asset.common.port.DirectoryUser;
import com.asset.common.port.DirectoryPort;
import com.asset.mapper.asset.AssetScrapMapper;
import com.asset.service.asset.AssetService;
import com.asset.service.asset.AssetScrapService;
import com.asset.util.NoGenerator;
import com.asset.util.SecurityUtils;
import com.asset.vo.asset.AssetScrapVO;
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
public class AssetScrapServiceImpl extends ServiceImpl<AssetScrapMapper, AssetScrap> implements AssetScrapService {
    private static final int STATUS_PENDING = 1;
    private static final int STATUS_APPROVED = 2;
    private static final int STATUS_REJECTED = 3;
    private static final int STATUS_DISPOSED = 4;

    private final AssetService assetService;
    private final DirectoryPort directoryPort;


    @Override
    public PageResult<AssetScrapVO> pageScraps(AssetScrapQueryDTO query) {
        String keyword = query.getKeyword();
        List<Long> assetIds = assetIdsByKeyword(keyword);
        Page<AssetScrap> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), new LambdaQueryWrapper<AssetScrap>()
            .and(StringUtils.hasText(keyword), wrapper -> {
                wrapper.like(AssetScrap::getScrapNo, keyword)
                    .or()
                    .like(AssetScrap::getDisposalDesc, keyword);
                if (!assetIds.isEmpty()) {
                    wrapper.or().in(AssetScrap::getAssetId, assetIds);
                }
            })
            .like(StringUtils.hasText(query.getScrapNo()), AssetScrap::getScrapNo, query.getScrapNo())
            .eq(query.getAssetId() != null, AssetScrap::getAssetId, query.getAssetId())
            .eq(query.getStatus() != null, AssetScrap::getStatus, query.getStatus())
            .orderByDesc(AssetScrap::getCreateTime));
        List<AssetScrapVO> records = page.getRecords().stream().map(this::toVO).toList();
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createScrap(AssetScrapCreateDTO dto) {
        Asset asset = assetService.requireAsset(dto.getAssetId());
        if (asset.getStatus() == AssetService.STATUS_SCRAPPED || asset.getStatus() == AssetService.STATUS_RETURNING || asset.getStatus() == AssetService.STATUS_REPAIRING) {
            throw new BusinessException("当前资产状态不可报废");
        }
        AssetScrap scrap = new AssetScrap();
        scrap.setScrapNo(NoGenerator.next("BF"));
        scrap.setAssetId(dto.getAssetId());
        scrap.setUserId(SecurityUtils.currentUserId());
        scrap.setReason(dto.getReason());
        scrap.setStatus(STATUS_PENDING);
        save(scrap);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveScrap(Long id, AssetScrapApproveDTO dto) {
        AssetScrap scrap = requireScrap(id);
        if (scrap.getStatus() != STATUS_PENDING) {
            throw new BusinessException("仅待审批报废单可审批");
        }
        scrap.setApproveUserId(SecurityUtils.currentUserId());
        scrap.setApproveTime(LocalDateTime.now());
        scrap.setApproveComment(dto.getApproveComment());
        if (dto.getStatus() == STATUS_APPROVED) {
            Asset asset = assetService.requireAsset(scrap.getAssetId());
            if (asset.getStatus() == AssetService.STATUS_SCRAPPED) {
                throw new BusinessException("资产已报废");
            }
            scrap.setStatus(STATUS_APPROVED);
        } else if (dto.getStatus() == STATUS_REJECTED) {
            scrap.setStatus(STATUS_REJECTED);
        } else {
            throw new BusinessException("审批状态不允许");
        }
        updateById(scrap);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disposeScrap(Long id, AssetScrapDisposeDTO dto) {
        AssetScrap scrap = requireScrap(id);
        if (scrap.getStatus() != STATUS_APPROVED) {
            throw new BusinessException("仅已通过报废单可处置");
        }
        scrap.setStatus(STATUS_DISPOSED);
        scrap.setDisposalMethod(dto.getDisposalMethod());
        scrap.setDisposalDesc(dto.getDisposalDesc());
        scrap.setDisposalTime(LocalDateTime.now());
        updateById(scrap);
        Asset asset = assetService.requireAsset(scrap.getAssetId());
        if (asset.getStatus() == AssetService.STATUS_RETURNING || asset.getStatus() == AssetService.STATUS_REPAIRING) {
            throw new BusinessException("当前资产状态不可处置报废");
        }
        if (!assetService.updateHolderAndStatus(asset.getAssetId(), asset.getVersion(), asset.getDeptId(), null,
            AssetService.STATUS_SCRAPPED)) {
            throw new BusinessException(409, "资产状态已变化，请刷新后重试");
        }
    }

    private AssetScrap requireScrap(Long id) {
        AssetScrap scrap = getById(id);
        if (scrap == null) {
            throw new BusinessException(404, "报废单不存在");
        }
        return scrap;
    }

    private AssetScrapVO toVO(AssetScrap scrap) {
        AssetScrapVO vo = new AssetScrapVO();
        BeanUtils.copyProperties(scrap, vo);
        Asset asset = assetService.getById(scrap.getAssetId());
        if (asset != null) {
            vo.setAssetName(asset.getAssetName());
            vo.setAssetCode(asset.getAssetCode());
        }
        DirectoryUser user = directoryPort.findUser(scrap.getUserId());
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
