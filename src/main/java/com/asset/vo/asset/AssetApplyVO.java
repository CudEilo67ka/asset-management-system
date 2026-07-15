package com.asset.vo.asset;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class AssetApplyVO {
    private Long applyId;
    private String applyNo;
    private Long userId;
    private String userName;
    private Long deptId;
    private String deptName;
    private Long categoryId;
    private String categoryName;
    private Integer applyCount;
    private String reason;
    private Integer status;
    private Long approveUserId;
    private LocalDateTime approveTime;
    private String approveComment;
    private Long assetId;
    private String assetName;
    private List<Long> assetIds;
    private List<String> assetNames;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
}
