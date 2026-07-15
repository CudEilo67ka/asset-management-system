package com.asset.vo.asset;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AssetDepreciationVO {
    private Long depreciationId;
    private Long assetId;
    private String assetCode;
    private String assetName;
    private String period;
    private BigDecimal originalValue;
    private BigDecimal depreciationAmount;
    private BigDecimal accumulatedDepreciation;
    private BigDecimal netValue;
    private LocalDateTime createTime;
}
