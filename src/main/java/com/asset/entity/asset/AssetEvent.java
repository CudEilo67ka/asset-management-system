package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_event")
public class AssetEvent {
    @TableId(type = IdType.AUTO)
    private Long eventId;
    private Long assetId;
    private String eventType;
    private String sourceType;
    private Long sourceId;
    private Integer beforeStatus;
    private Integer afterStatus;
    private Long operatorId;
    private String eventData;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
