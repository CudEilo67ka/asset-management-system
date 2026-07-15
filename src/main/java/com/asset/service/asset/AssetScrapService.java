package com.asset.service.asset;

import com.asset.common.PageResult;
import com.asset.dto.asset.AssetScrapApproveDTO;
import com.asset.dto.asset.AssetScrapCreateDTO;
import com.asset.dto.asset.AssetScrapDisposeDTO;
import com.asset.dto.asset.AssetScrapQueryDTO;
import com.asset.entity.asset.AssetScrap;
import com.asset.vo.asset.AssetScrapVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface AssetScrapService extends IService<AssetScrap> {
    PageResult<AssetScrapVO> pageScraps(AssetScrapQueryDTO query);

    void createScrap(AssetScrapCreateDTO dto);

    void approveScrap(Long id, AssetScrapApproveDTO dto);

    void disposeScrap(Long id, AssetScrapDisposeDTO dto);
}
