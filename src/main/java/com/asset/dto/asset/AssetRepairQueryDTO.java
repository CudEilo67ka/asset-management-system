package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetRepairQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String keyword;
    private String repairNo;
    private Long assetId;
    private Long userId;
    private Integer status;
}
