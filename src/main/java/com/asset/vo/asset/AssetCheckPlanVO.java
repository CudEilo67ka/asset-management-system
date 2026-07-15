package com.asset.vo.asset;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AssetCheckPlanVO {
    private Long planId;
    private String planName;
    private Integer planType;
    private Long categoryId;
    private String categoryName;
    private Long deptId;
    private String deptName;
    private LocalDate deadline;
    private String checkUserIds;
    private Integer status;
    private Integer totalCount;
    private Integer checkedCount;
    private Integer profitCount;
    private Integer lossCount;
    private Long createUserId;
    private String createUserName;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
