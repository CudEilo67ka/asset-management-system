package com.asset.vo.asset;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AssetReturnVO {
    private Long returnId;
    private String returnNo;
    private Long assetId;
    private String assetName;
    private String assetCode;
    private Long userId;
    private String userName;
    private Long deptId;
    private String deptName;
    private String reason;
    private Integer status;
    private Long confirmUserId;
    private LocalDateTime confirmTime;
    private String confirmComment;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
