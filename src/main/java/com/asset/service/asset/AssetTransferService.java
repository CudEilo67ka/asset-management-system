package com.asset.service.asset;

import com.asset.common.PageResult;
import com.asset.dto.asset.AssetTransferApproveDTO;
import com.asset.dto.asset.AssetTransferCreateDTO;
import com.asset.dto.asset.AssetTransferQueryDTO;
import com.asset.entity.asset.AssetTransfer;
import com.asset.vo.asset.AssetTransferVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface AssetTransferService extends IService<AssetTransfer> {
    PageResult<AssetTransferVO> pageTransfers(AssetTransferQueryDTO query);

    void createTransfer(AssetTransferCreateDTO dto);

    void approveTransfer(Long id, AssetTransferApproveDTO dto);
}
