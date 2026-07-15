package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetReturnQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String keyword;
    private String returnNo;
    private String assetName;
    private Long userId;
    private Integer status;
}
