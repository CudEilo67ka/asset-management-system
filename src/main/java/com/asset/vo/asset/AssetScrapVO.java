package com.asset.vo.asset;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AssetScrapVO {
    private Long scrapId;
    private String scrapNo;
    private Long assetId;
    private String assetName;
    private String assetCode;
    private Long userId;
    private String userName;
    private String reason;
    private Integer status;
    private Long approveUserId;
    private LocalDateTime approveTime;
    private String approveComment;
    private Integer disposalMethod;
    private String disposalDesc;
    private LocalDateTime disposalTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
