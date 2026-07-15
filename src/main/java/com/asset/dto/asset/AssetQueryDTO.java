package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String keyword;
    private String assetCode;
    private String assetName;
    private Long categoryId;
    private Long deptId;
    private Long userId;
    private Integer status;
}
