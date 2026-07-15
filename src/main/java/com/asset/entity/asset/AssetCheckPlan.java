package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_check_plan")
public class AssetCheckPlan {
    @TableId(type = IdType.AUTO)
    private Long planId;

    private String planName;

    private Integer planType;

    private Long categoryId;

    private Long deptId;

    private LocalDate deadline;

    private String checkUserIds;

    private Integer status;

    private Integer totalCount;

    private Integer checkedCount;

    private Integer profitCount;

    private Integer lossCount;

    private Long createUserId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

}
