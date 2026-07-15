package com.asset.dto.asset;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssetCheckResultDTO {
    @NotNull(message = "资产ID不能为空")
    private Long assetId;

    @NotNull(message = "盘点状态不能为空")
    private Integer checkStatus;

    private String remark;
}
