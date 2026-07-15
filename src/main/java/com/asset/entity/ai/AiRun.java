package com.asset.entity.ai;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ai_run")
public class AiRun {
    @TableId(type = IdType.AUTO) private Long runId;
    private String runNo;
    private Long sessionId;
    private Long userId;
    private String model;
    private String status;
    private Integer inputTokens;
    private Integer outputTokens;
    private Long durationMs;
    private String errorCode;
    private String errorMessage;
    private LocalDateTime startedTime;
    private LocalDateTime finishedTime;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createTime;
}
