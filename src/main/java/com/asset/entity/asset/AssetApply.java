package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_apply")
public class AssetApply {
    @TableId(type = IdType.AUTO)
    private Long applyId;

    private String applyNo;

    private Long userId;

    private Long deptId;

    private Long categoryId;

    private Integer applyCount;

    private String reason;

    private Integer status;

    private Long approveUserId;

    private LocalDateTime approveTime;

    private String approveComment;

    private Long assetId;

    @Version
    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

}
