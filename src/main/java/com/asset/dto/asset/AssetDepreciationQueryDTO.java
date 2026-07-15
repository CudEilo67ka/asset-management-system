package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetDepreciationQueryDTO {
    private Integer page;
    private Integer pageSize;
    private String keyword;
    private Long assetId;
    private String period;
}
