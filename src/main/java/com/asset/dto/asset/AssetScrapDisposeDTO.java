package com.asset.dto.asset;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssetScrapDisposeDTO {
    @NotNull
    private Integer disposalMethod;
    private String disposalDesc;
}
