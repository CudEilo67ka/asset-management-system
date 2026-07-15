package com.asset.vo.asset;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AssetTransferVO {
    private Long transferId;
    private String transferNo;
    private Long assetId;
    private String assetName;
    private String assetCode;
    private Long fromDeptId;
    private String fromDeptName;
    private Long fromUserId;
    private String fromUserName;
    private Long toDeptId;
    private String toDeptName;
    private Long toUserId;
    private String toUserName;
    private String reason;
    private Integer status;
    private Long applyUserId;
    private Long approveUserId;
    private LocalDateTime approveTime;
    private String approveComment;
    private LocalDateTime executeTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
