package com.asset.service.asset;

import com.asset.common.PageResult;
import com.asset.dto.asset.AssetDepreciationCalculateDTO;
import com.asset.dto.asset.AssetDepreciationQueryDTO;
import com.asset.entity.asset.AssetDepreciation;
import com.asset.vo.asset.AssetDepreciationVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface AssetDepreciationService extends IService<AssetDepreciation> {
    PageResult<AssetDepreciationVO> pageDepreciations(AssetDepreciationQueryDTO query);

    void calculate(AssetDepreciationCalculateDTO dto);
}
