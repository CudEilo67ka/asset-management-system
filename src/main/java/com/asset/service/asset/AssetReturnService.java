package com.asset.service.asset;

import com.asset.common.PageResult;
import com.asset.dto.asset.AssetReturnConfirmDTO;
import com.asset.dto.asset.AssetReturnCreateDTO;
import com.asset.dto.asset.AssetReturnQueryDTO;
import com.asset.entity.asset.AssetReturn;
import com.asset.vo.asset.AssetReturnVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface AssetReturnService extends IService<AssetReturn> {
    PageResult<AssetReturnVO> pageReturns(AssetReturnQueryDTO query);

    PageResult<AssetReturnVO> pageMyReturns(AssetReturnQueryDTO query);

    void createReturn(Long assetId, AssetReturnCreateDTO dto);

    void confirmReturn(Long id, AssetReturnConfirmDTO dto);

    void rejectReturn(Long id, AssetReturnConfirmDTO dto);

    void cancelReturn(Long id);
}
