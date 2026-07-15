package com.asset.service.impl;

import com.asset.entity.asset.AssetCheckResult;
import com.asset.mapper.asset.AssetCheckResultMapper;
import com.asset.service.asset.AssetCheckResultService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class AssetCheckResultServiceImpl extends ServiceImpl<AssetCheckResultMapper, AssetCheckResult> implements AssetCheckResultService {
}
