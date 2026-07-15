package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetTransferCreateDTO {
    private Long assetId;
    private Long toDeptId;
    private Long toUserId;
    private String reason;
}
