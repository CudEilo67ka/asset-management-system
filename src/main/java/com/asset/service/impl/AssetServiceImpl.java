package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.asset.AssetAssignDTO;
import com.asset.dto.asset.AssetCreateDTO;
import com.asset.dto.asset.AssetQueryDTO;
import com.asset.dto.asset.AssetUpdateDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetCategory;
import com.asset.common.port.DirectoryDepartment;
import com.asset.common.port.DirectoryPort;
import com.asset.common.port.DirectoryUser;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.service.asset.AssetService;
import com.asset.service.asset.AssetEventService;
import com.asset.util.NoGenerator;
import com.asset.util.SecurityUtils;
import com.asset.vo.asset.AssetVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AssetServiceImpl extends ServiceImpl<AssetMapper, Asset> implements AssetService {

    private final AssetCategoryMapper categoryMapper;
    private final DirectoryPort directoryPort;
    private final AssetEventService assetEventService;

    @Override
    public PageResult<AssetVO> pageAssets(AssetQueryDTO query) {
        return pageResult(query, false);
    }

    @Override
    public PageResult<AssetVO> pageMyAssets(AssetQueryDTO query) {
        query.setUserId(SecurityUtils.currentUserId());
        return pageResult(query, true);
    }

    @Override
    public AssetVO getAssetDetail(Long id) {
        return toVO(requireAsset(id));
    }

    @Override
    public AssetVO getMyAssetDetail(Long id) {
        Asset asset = requireAsset(id);
        if (!SecurityUtils.currentUserId().equals(asset.getUserId())) {
            throw new BusinessException(403, "无权查看该资产");
        }
        return toVO(asset);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createAsset(AssetCreateDTO dto) {
        int quantity = dto.getQuantity() == null || dto.getQuantity() < 1 ? 1 : dto.getQuantity();
        for (int i = 0; i < quantity; i++) {
            createSingleAsset(dto, StringUtils.hasText(dto.getAssetCode()) && quantity == 1 ? dto.getAssetCode() : null);
        }
    }

    @Override
    public List<AssetVO> listAssetsForExport(AssetQueryDTO query) {
        List<Asset> assets = list(wrapper(query));
        Set<Long> categoryIds = assets.stream().map(Asset::getCategoryId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Set<Long> deptIds = assets.stream().map(Asset::getDeptId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Set<Long> userIds = assets.stream().map(Asset::getUserId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, AssetCategory> categories = categoryIds.isEmpty() ? Map.of() : categoryMapper.selectBatchIds(categoryIds).stream()
            .collect(Collectors.toMap(AssetCategory::getCategoryId, value -> value));
        Map<Long, DirectoryDepartment> departments = deptIds.isEmpty() ? Map.of() : directoryPort.findDepartmentsByIds(deptIds).values().stream()
            .collect(Collectors.toMap(DirectoryDepartment::deptId, value -> value));
        Map<Long, DirectoryUser> users = userIds.isEmpty() ? Map.of() : directoryPort.findUsersByIds(userIds).values().stream()
            .collect(Collectors.toMap(DirectoryUser::userId, value -> value));
        return assets.stream().map(asset -> toExportVO(asset, categories, departments, users)).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createImportedAsset(AssetCreateDTO dto) {
        return createSingleAsset(dto, dto.getAssetCode()).getAssetId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAsset(Long id, AssetUpdateDTO dto) {
        Asset asset = requireAsset(id);
        if (asset.getStatus() == STATUS_SCRAPPED) {
            throw new BusinessException("已报废资产不可编辑");
        }
        BeanUtils.copyProperties(dto, asset);
        if (dto.getUnitPrice() != null) {
            asset.setTotalPrice(dto.getUnitPrice().multiply(BigDecimal.valueOf(asset.getQuantity() == null ? 1 : asset.getQuantity())));
        }
        updateById(asset);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAsset(Long id) {
        Asset asset = requireAsset(id);
        if (asset.getStatus() != STATUS_IN_STOCK) {
            throw new BusinessException("仅在库资产可删除");
        }
        removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignAsset(Long id, AssetAssignDTO dto) {
        Asset asset = requireAsset(id);
        if (asset.getStatus() != STATUS_IN_STOCK) {
            throw new BusinessException("仅在库资产可分配");
        }
        asset.setUserId(dto.getUserId());
        asset.setDeptId(dto.getDeptId());
        asset.setLocation(dto.getLocation());
        asset.setStatus(STATUS_IN_USE);
        if (!updateById(asset)) throw new BusinessException(409, "资产状态已变化");
        java.util.Map<String, Object> eventData = new java.util.LinkedHashMap<>();
        eventData.put("userId", dto.getUserId());
        eventData.put("deptId", dto.getDeptId());
        assetEventService.recordStatusChange(id, "asset.assigned", "asset", id, STATUS_IN_STOCK, STATUS_IN_USE, eventData);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reclaimAsset(Long id) {
        Asset asset = requireAsset(id);
        if (asset.getStatus() != STATUS_IN_USE) {
            throw new BusinessException("仅使用中资产可回收");
        }
        if (!updateHolderAndStatus(id, asset.getVersion(), asset.getDeptId(), null, STATUS_IN_STOCK)) {
            throw new BusinessException(409, "资产状态已变化");
        }
        assetEventService.recordStatusChange(id, "asset.reclaimed", "asset", id, STATUS_IN_USE, STATUS_IN_STOCK,
            java.util.Map.of());
    }

    @Override
    public boolean updateHolderAndStatus(Long assetId, Integer expectedVersion, Long deptId, Long userId, Integer status) {
        LambdaUpdateWrapper<Asset> update = new LambdaUpdateWrapper<Asset>()
            .eq(Asset::getAssetId, assetId)
            .eq(expectedVersion != null, Asset::getVersion, expectedVersion)
            .set(Asset::getDeptId, deptId)
            .set(Asset::getUserId, userId)
            .set(Asset::getStatus, status)
            .set(Asset::getUpdateTime, LocalDateTime.now())
            .setSql("version = version + 1");
        return update(update);
    }

    @Override
    public Asset requireAsset(Long id) {
        Asset asset = getById(id);
        if (asset == null) {
            throw new BusinessException(404, "资产不存在");
        }
        return asset;
    }

    AssetVO toVO(Asset asset) {
        AssetVO vo = new AssetVO();
        BeanUtils.copyProperties(asset, vo);
        if (asset.getCategoryId() != null) {
            AssetCategory category = categoryMapper.selectById(asset.getCategoryId());
            vo.setCategoryName(category == null ? null : category.getCategoryName());
        }
        if (asset.getDeptId() != null) {
            DirectoryDepartment dept = directoryPort.findDepartment(asset.getDeptId());
            vo.setDeptName(dept == null ? null : dept.deptName());
        }
        if (asset.getUserId() != null) {
            DirectoryUser user = directoryPort.findUser(asset.getUserId());
            vo.setUserName(user == null ? null : user.realName());
        }
        return vo;
    }

    private AssetVO toExportVO(Asset asset, Map<Long, AssetCategory> categories,
                               Map<Long, DirectoryDepartment> departments, Map<Long, DirectoryUser> users) {
        AssetVO vo = new AssetVO();
        BeanUtils.copyProperties(asset, vo);
        AssetCategory category = asset.getCategoryId() == null ? null : categories.get(asset.getCategoryId());
        DirectoryDepartment dept = asset.getDeptId() == null ? null : departments.get(asset.getDeptId());
        DirectoryUser user = asset.getUserId() == null ? null : users.get(asset.getUserId());
        vo.setCategoryName(category == null ? null : category.getCategoryName());
        vo.setDeptName(dept == null ? null : dept.deptName());
        vo.setUserName(user == null ? null : user.realName());
        return vo;
    }

    private PageResult<AssetVO> pageResult(AssetQueryDTO query, boolean myAssets) {
        Page<Asset> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), wrapper(query));
        List<AssetVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, page.getTotal(), page(query.getPage()), size(query.getPageSize()));
    }

    private LambdaQueryWrapper<Asset> wrapper(AssetQueryDTO query) {
        String keyword = query.getKeyword();
        return new LambdaQueryWrapper<Asset>()
            .and(StringUtils.hasText(keyword), wrapper -> wrapper
                .like(Asset::getAssetCode, keyword)
                .or()
                .like(Asset::getAssetName, keyword)
                .or()
                .like(Asset::getBrand, keyword)
                .or()
                .like(Asset::getModel, keyword))
            .like(StringUtils.hasText(query.getAssetCode()), Asset::getAssetCode, query.getAssetCode())
            .like(StringUtils.hasText(query.getAssetName()), Asset::getAssetName, query.getAssetName())
            .eq(query.getCategoryId() != null, Asset::getCategoryId, query.getCategoryId())
            .eq(query.getDeptId() != null, Asset::getDeptId, query.getDeptId())
            .eq(query.getUserId() != null, Asset::getUserId, query.getUserId())
            .eq(query.getStatus() != null, Asset::getStatus, query.getStatus())
            .orderByDesc(Asset::getCreateTime);
    }

    private Asset createSingleAsset(AssetCreateDTO dto, String requestedCode) {
        Asset asset = new Asset();
        BeanUtils.copyProperties(dto, asset);
        asset.setQuantity(1);
        asset.setAssetCode(StringUtils.hasText(requestedCode) ? requestedCode : NoGenerator.next("AST"));
        if (count(new LambdaQueryWrapper<Asset>().eq(Asset::getAssetCode, asset.getAssetCode())) > 0) {
            throw new BusinessException(409, "资产编码已存在");
        }
        asset.setUnit(StringUtils.hasText(asset.getUnit()) ? asset.getUnit() : "台");
        asset.setTotalPrice(dto.getUnitPrice());
        asset.setOriginalValue(dto.getOriginalValue() == null ? dto.getUnitPrice() : dto.getOriginalValue());
        asset.setAccumulatedDepreciation(BigDecimal.ZERO);
        asset.setStatus(dto.getUserId() == null ? STATUS_IN_STOCK : STATUS_IN_USE);
        asset.setVersion(0);
        save(asset);
        return asset;
    }

    private int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int size(Integer size) {
        return size == null || size < 1 ? 10 : size;
    }
}
