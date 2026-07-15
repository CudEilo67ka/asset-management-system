package com.asset.entity.ai;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ai_run_event")
public class AiRunEvent {
    @TableId(type = IdType.AUTO) private Long eventId;
    private Long runId;
    private Integer sequenceNo;
    private String eventType;
    private String eventData;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createTime;
}
