package com.asset.service.asset;

import com.asset.common.PageResult;
import com.asset.dto.asset.AssetAssignDTO;
import com.asset.dto.asset.AssetCreateDTO;
import com.asset.dto.asset.AssetQueryDTO;
import com.asset.dto.asset.AssetUpdateDTO;
import com.asset.entity.asset.Asset;
import com.asset.vo.asset.AssetVO;
import com.baomidou.mybatisplus.extension.service.IService;
import java.util.List;

public interface AssetService extends IService<Asset> {
    PageResult<AssetVO> pageAssets(AssetQueryDTO query);

    PageResult<AssetVO> pageMyAssets(AssetQueryDTO query);

    AssetVO getAssetDetail(Long id);

    AssetVO getMyAssetDetail(Long id);

    void createAsset(AssetCreateDTO dto);

    void updateAsset(Long id, AssetUpdateDTO dto);

    void deleteAsset(Long id);

    void assignAsset(Long id, AssetAssignDTO dto);

    void reclaimAsset(Long id);

    boolean updateHolderAndStatus(Long assetId, Integer expectedVersion, Long deptId, Long userId, Integer status);

    List<AssetVO> listAssetsForExport(AssetQueryDTO query);

    Long createImportedAsset(AssetCreateDTO dto);
}
