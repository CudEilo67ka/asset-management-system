package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.asset.AssetDepreciationCalculateDTO;
import com.asset.dto.asset.AssetDepreciationQueryDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetDepreciation;
import com.asset.mapper.asset.AssetDepreciationMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.service.asset.AssetDepreciationService;
import com.asset.vo.asset.AssetDepreciationVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AssetDepreciationServiceImpl extends ServiceImpl<AssetDepreciationMapper, AssetDepreciation> implements AssetDepreciationService {
    private static final int STATUS_SCRAPPED = 4;
    private static final BigDecimal DEFAULT_SALVAGE_RATE = new BigDecimal("0.0500");

    private final AssetMapper assetMapper;

    @Override
    public PageResult<AssetDepreciationVO> pageDepreciations(AssetDepreciationQueryDTO query) {
        String keyword = query.getKeyword();
        List<Long> assetIds = assetIdsByKeyword(keyword);
        Page<AssetDepreciation> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())),
            new LambdaQueryWrapper<AssetDepreciation>()
                .and(StringUtils.hasText(keyword), wrapper -> {
                    wrapper.like(AssetDepreciation::getPeriod, keyword);
                    if (!assetIds.isEmpty()) {
                        wrapper.or().in(AssetDepreciation::getAssetId, assetIds);
                    }
                })
                .eq(query.getAssetId() != null, AssetDepreciation::getAssetId, query.getAssetId())
                .eq(StringUtils.hasText(query.getPeriod()), AssetDepreciation::getPeriod, query.getPeriod())
                .orderByDesc(AssetDepreciation::getPeriod)
                .orderByDesc(AssetDepreciation::getDepreciationId));
        List<AssetDepreciationVO> records = page.getRecords().stream().map(this::toVO).toList();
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void calculate(AssetDepreciationCalculateDTO dto) {
        if (count(new LambdaQueryWrapper<AssetDepreciation>().eq(AssetDepreciation::getPeriod, dto.getPeriod())) > 0) {
            throw new BusinessException(409, "该期间已计提折旧");
        }
        List<Asset> assets = assetMapper.selectList(new LambdaQueryWrapper<Asset>()
            .ne(Asset::getStatus, STATUS_SCRAPPED)
            .isNotNull(Asset::getOriginalValue)
            .isNotNull(Asset::getUsefulLife));
        for (Asset asset : assets) {
            if (asset.getUsefulLife() == null || asset.getUsefulLife() <= 0 || asset.getOriginalValue() == null) {
                continue;
            }
            BigDecimal originalValue = asset.getOriginalValue();
            BigDecimal salvageRate = asset.getSalvageRate() == null ? DEFAULT_SALVAGE_RATE : asset.getSalvageRate();
            BigDecimal depreciable = originalValue.multiply(BigDecimal.ONE.subtract(salvageRate)).setScale(2, RoundingMode.HALF_UP);
            BigDecimal accumulated = asset.getAccumulatedDepreciation() == null ? BigDecimal.ZERO : asset.getAccumulatedDepreciation();
            if (accumulated.compareTo(depreciable) >= 0) {
                continue;
            }
            BigDecimal amount = calculateAmount(asset, originalValue, depreciable, accumulated);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal newAccumulated = accumulated.add(amount).min(depreciable).setScale(2, RoundingMode.HALF_UP);
            BigDecimal netValue = originalValue.subtract(newAccumulated).setScale(2, RoundingMode.HALF_UP);
            AssetDepreciation depreciation = new AssetDepreciation();
            depreciation.setAssetId(asset.getAssetId());
            depreciation.setPeriod(dto.getPeriod());
            depreciation.setOriginalValue(originalValue);
            depreciation.setDepreciationAmount(amount);
            depreciation.setAccumulatedDepreciation(newAccumulated);
            depreciation.setNetValue(netValue);
            save(depreciation);
            asset.setAccumulatedDepreciation(newAccumulated);
            assetMapper.updateById(asset);
        }
    }

    private BigDecimal calculateAmount(Asset asset, BigDecimal originalValue, BigDecimal depreciable, BigDecimal accumulated) {
        BigDecimal straight = depreciable.divide(BigDecimal.valueOf(asset.getUsefulLife()), 2, RoundingMode.HALF_UP);
        BigDecimal amount = straight;
        if (asset.getDepreciationMethod() != null && asset.getDepreciationMethod() == 2) {
            amount = straight.multiply(new BigDecimal("2")).setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal remaining = depreciable.subtract(accumulated).setScale(2, RoundingMode.HALF_UP);
        return amount.min(remaining).min(originalValue).setScale(2, RoundingMode.HALF_UP);
    }

    private AssetDepreciationVO toVO(AssetDepreciation depreciation) {
        AssetDepreciationVO vo = new AssetDepreciationVO();
        BeanUtils.copyProperties(depreciation, vo);
        Asset asset = assetMapper.selectById(depreciation.getAssetId());
        if (asset != null) {
            vo.setAssetCode(asset.getAssetCode());
            vo.setAssetName(asset.getAssetName());
        }
        return vo;
    }

    private int page(Integer page) { return page == null || page < 1 ? 1 : page; }

    private int size(Integer size) { return size == null || size < 1 ? 10 : size; }
}
