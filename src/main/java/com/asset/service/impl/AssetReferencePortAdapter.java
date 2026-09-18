package com.asset.service.impl;

import com.asset.common.port.AssetReferencePort;
import com.asset.entity.asset.Asset;
import com.asset.mapper.asset.AssetMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AssetReferencePortAdapter implements AssetReferencePort {
    private final AssetMapper assetMapper;

    @Override
    public boolean existsByDepartmentId(Long deptId) {
        return deptId != null && assetMapper.selectCount(new LambdaQueryWrapper<Asset>().eq(Asset::getDeptId, deptId)) > 0;
    }
}