package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetCheckPlanQueryDTO {
    private Integer page;
    private Integer pageSize;
    private String keyword;
    private String planName;
    private Integer planType;
    private Integer status;
}
