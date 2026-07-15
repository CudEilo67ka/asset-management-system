package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetTransferQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String keyword;
    private String transferNo;
    private Long assetId;
    private Integer status;
}
