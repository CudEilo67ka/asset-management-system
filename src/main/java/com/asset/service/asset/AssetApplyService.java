package com.asset.service.asset;

import com.asset.common.PageResult;
import com.asset.dto.asset.AssetApplyApproveDTO;
import com.asset.dto.asset.AssetApplyCreateDTO;
import com.asset.dto.asset.AssetApplyQueryDTO;
import com.asset.entity.asset.AssetApply;
import com.asset.vo.asset.AssetApplyVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface AssetApplyService extends IService<AssetApply> {
    PageResult<AssetApplyVO> pageApplies(AssetApplyQueryDTO query);

    PageResult<AssetApplyVO> pageMyApplies(AssetApplyQueryDTO query);

    AssetApplyVO getApplyDetail(Long id);

    void createApply(AssetApplyCreateDTO dto);

    void approveApply(Long id, AssetApplyApproveDTO dto);

    void cancelApply(Long id);
}
