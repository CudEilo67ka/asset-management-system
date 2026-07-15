package com.asset.service.asset;

import com.asset.common.PageResult;
import com.asset.dto.asset.AssetRepairAcceptDTO;
import com.asset.dto.asset.AssetRepairCompleteDTO;
import com.asset.dto.asset.AssetRepairCreateDTO;
import com.asset.dto.asset.AssetRepairQueryDTO;
import com.asset.entity.asset.AssetRepair;
import com.asset.vo.asset.AssetRepairVO;
import com.baomidou.mybatisplus.extension.service.IService;
import java.util.List;

public interface AssetRepairService extends IService<AssetRepair> {
    PageResult<AssetRepairVO> pageRepairs(AssetRepairQueryDTO query);

    PageResult<AssetRepairVO> pageMyRepairs(AssetRepairQueryDTO query);

    AssetRepairVO getRepairDetail(Long id);

    List<AssetRepair> listRepairHistoryByAssetIds(List<Long> assetIds);

    void createRepair(AssetRepairCreateDTO dto);

    void acceptRepair(Long id, AssetRepairAcceptDTO dto);

    void completeRepair(Long id, AssetRepairCompleteDTO dto);
}
