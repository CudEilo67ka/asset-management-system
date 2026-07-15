package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.dto.asset.AssetCategoryDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetCategory;
import com.asset.mapper.asset.AssetCategoryMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.service.asset.AssetCategoryService;
import com.asset.vo.asset.AssetCategoryVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AssetCategoryServiceImpl extends ServiceImpl<AssetCategoryMapper, AssetCategory> implements AssetCategoryService {
    private final AssetMapper assetMapper;

    @Override
    public List<AssetCategoryVO> treeCategories() {
        List<AssetCategoryVO> nodes = list(new LambdaQueryWrapper<AssetCategory>().orderByAsc(AssetCategory::getSortOrder).orderByAsc(AssetCategory::getCategoryId))
            .stream().map(this::toVO).toList();
        return buildTree(nodes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createCategory(AssetCategoryDTO dto) {
        checkUnique(null, dto.getCategoryCode());
        AssetCategory category = new AssetCategory();
        BeanUtils.copyProperties(dto, category);
        fillDefaults(category);
        save(category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCategory(Long id, AssetCategoryDTO dto) {
        AssetCategory category = requireCategory(id);
        checkUnique(id, dto.getCategoryCode());
        BeanUtils.copyProperties(dto, category);
        fillDefaults(category);
        updateById(category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long id) {
        requireCategory(id);
        if (count(new LambdaQueryWrapper<AssetCategory>().eq(AssetCategory::getParentId, id)) > 0) {
            throw new BusinessException(409, "存在子分类，不能删除");
        }
        if (assetMapper.selectCount(new LambdaQueryWrapper<Asset>().eq(Asset::getCategoryId, id)) > 0) {
            throw new BusinessException(409, "分类已关联资产，不能删除");
        }
        removeById(id);
    }

    private void checkUnique(Long id, String categoryCode) {
        if (count(new LambdaQueryWrapper<AssetCategory>().eq(AssetCategory::getCategoryCode, categoryCode).ne(id != null, AssetCategory::getCategoryId, id)) > 0) {
            throw new BusinessException(409, "分类编码已存在");
        }
    }

    private List<AssetCategoryVO> buildTree(List<AssetCategoryVO> nodes) {
        Map<Long, AssetCategoryVO> map = new LinkedHashMap<>();
        nodes.forEach(node -> map.put(node.getCategoryId(), node));
        List<AssetCategoryVO> roots = new ArrayList<>();
        for (AssetCategoryVO node : nodes) {
            AssetCategoryVO parent = map.get(node.getParentId());
            if (parent == null || node.getParentId() == null || node.getParentId() == 0) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        sort(roots);
        return roots;
    }

    private void sort(List<AssetCategoryVO> nodes) {
        nodes.sort(Comparator.comparing(AssetCategoryVO::getSortOrder, Comparator.nullsLast(Integer::compareTo)).thenComparing(AssetCategoryVO::getCategoryId));
        nodes.forEach(node -> sort(node.getChildren()));
    }

    private void fillDefaults(AssetCategory category) {
        category.setParentId(category.getParentId() == null ? 0L : category.getParentId());
        category.setSortOrder(category.getSortOrder() == null ? 0 : category.getSortOrder());
        category.setStatus(category.getStatus() == null ? 1 : category.getStatus());
    }

    private AssetCategory requireCategory(Long id) {
        AssetCategory category = getById(id);
        if (category == null) {
            throw new BusinessException(404, "资产分类不存在");
        }
        return category;
    }

    private AssetCategoryVO toVO(AssetCategory category) {
        AssetCategoryVO vo = new AssetCategoryVO();
        BeanUtils.copyProperties(category, vo);
        return vo;
    }
}
