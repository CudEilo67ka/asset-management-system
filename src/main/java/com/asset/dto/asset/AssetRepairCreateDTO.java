package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetRepairCreateDTO {
    private Long assetId;
    private String faultDesc;
    private String faultImages;
}
