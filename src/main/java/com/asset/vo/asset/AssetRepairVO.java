package com.asset.vo.asset;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AssetRepairVO {
    private Long repairId;
    private String repairNo;
    private Long assetId;
    private String assetName;
    private String assetCode;
    private Long userId;
    private String userName;
    private String faultDesc;
    private String faultImages;
    private Integer status;
    private String repairUser;
    private String repairDesc;
    private BigDecimal repairCost;
    private LocalDateTime completeTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
