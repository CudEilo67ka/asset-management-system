package com.asset.dto.asset;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssetScrapApproveDTO {
    @NotNull
    private Integer status;
    private String approveComment;
}
