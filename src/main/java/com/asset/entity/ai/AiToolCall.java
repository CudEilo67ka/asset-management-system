package com.asset.entity.ai;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ai_tool_call")
public class AiToolCall {
    @TableId(type = IdType.AUTO) private Long callId;
    private Long runId;
    private Long planId;
    private String toolName;
    private String riskLevel;
    private String inputSummary;
    private String outputSummary;
    private String status;
    private Long durationMs;
    private String errorMessage;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createTime;
}
