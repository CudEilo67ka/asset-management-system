package com.asset.dto.asset;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssetAssignDTO {
    @NotNull
    private Long userId;
    private Long deptId;
    private String location;
}
