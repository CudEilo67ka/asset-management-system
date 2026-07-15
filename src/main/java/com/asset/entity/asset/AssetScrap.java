package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_scrap")
public class AssetScrap {
    @TableId(type = IdType.AUTO)
    private Long scrapId;

    private String scrapNo;

    private Long assetId;

    private Long userId;

    private String reason;

    private Integer status;

    private Long approveUserId;

    private LocalDateTime approveTime;

    private String approveComment;

    private Integer disposalMethod;

    private String disposalDesc;

    private LocalDateTime disposalTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

}
