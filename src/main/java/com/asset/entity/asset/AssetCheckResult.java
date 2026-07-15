package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_check_result")
public class AssetCheckResult {
    @TableId(type = IdType.AUTO)
    private Long resultId;

    private Long planId;

    private Long assetId;

    private Integer checkStatus;

    private Long checkUserId;

    private LocalDateTime checkTime;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

}
