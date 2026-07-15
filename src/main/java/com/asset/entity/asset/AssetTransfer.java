package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_transfer")
public class AssetTransfer {
    @TableId(type = IdType.AUTO)
    private Long transferId;

    private String transferNo;

    private Long assetId;

    private Long fromDeptId;

    private Long fromUserId;

    private Long toDeptId;

    private Long toUserId;

    private String reason;

    private Integer status;

    private Long applyUserId;

    private Long approveUserId;

    private LocalDateTime approveTime;

    private String approveComment;

    private LocalDateTime executeTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

}
