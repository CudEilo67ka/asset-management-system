package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetApplyQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String keyword;
    private String applyNo;
    private Long userId;
    private Integer status;
}
