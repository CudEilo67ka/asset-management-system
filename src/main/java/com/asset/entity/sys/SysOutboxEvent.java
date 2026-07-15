package com.asset.entity.sys;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("sys_outbox_event")
public class SysOutboxEvent {
    @TableId(type = IdType.AUTO)
    private Long eventId;
    private String eventKey;
    private String aggregateType;
    private String aggregateId;
    private String eventType;
    private Integer eventVersion;
    private String payload;
    private String status;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;
    private LocalDateTime publishedTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
