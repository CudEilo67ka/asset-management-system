package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_return")
public class AssetReturn {
    @TableId(type = IdType.AUTO)
    private Long returnId;

    private String returnNo;

    private Long assetId;

    private Long userId;

    private Long deptId;

    private String reason;

    private Integer status;

    private Long confirmUserId;

    private LocalDateTime confirmTime;

    private String confirmComment;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

}
