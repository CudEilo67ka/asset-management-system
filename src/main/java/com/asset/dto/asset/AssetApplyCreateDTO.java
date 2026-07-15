package com.asset.dto.asset;

import lombok.Data;

@Data
public class AssetApplyCreateDTO {
    private Long categoryId;
    private Integer applyCount = 1;
    private String reason;
}
