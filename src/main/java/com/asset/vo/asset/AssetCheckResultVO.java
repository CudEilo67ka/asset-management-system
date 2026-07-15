package com.asset.vo.asset;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AssetCheckResultVO {
    private Long resultId;
    private Long planId;
    private Long assetId;
    private String assetName;
    private String assetCode;
    private Integer checkStatus;
    private Long checkUserId;
    private String checkUserName;
    private LocalDateTime checkTime;
    private String remark;
    private LocalDateTime createTime;
}
