package com.asset.service.asset;

import com.asset.dto.asset.AssetCategoryDTO;
import com.asset.entity.asset.AssetCategory;
import com.asset.vo.asset.AssetCategoryVO;
import com.baomidou.mybatisplus.extension.service.IService;
import java.util.List;

public interface AssetCategoryService extends IService<AssetCategory> {
    List<AssetCategoryVO> treeCategories();

    void createCategory(AssetCategoryDTO dto);

    void updateCategory(Long id, AssetCategoryDTO dto);

    void deleteCategory(Long id);
}
