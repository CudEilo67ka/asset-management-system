package com.asset.dto.asset;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class AssetRepairCompleteDTO {
    private String repairUser;
    private String repairDesc;
    private BigDecimal repairCost;
}
