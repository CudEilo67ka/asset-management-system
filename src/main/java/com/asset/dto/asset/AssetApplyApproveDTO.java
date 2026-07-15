package com.asset.dto.asset;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Data;

@Data
public class AssetApplyApproveDTO {
    @NotNull
    private Integer status;
    private String approveComment;
    @Deprecated
    private Long assetId;
    private List<Long> assetIds;

    public List<Long> resolvedAssetIds() {
        if (assetIds != null && !assetIds.isEmpty()) {
            return assetIds;
        }
        return assetId == null ? List.of() : List.of(assetId);
    }
}
