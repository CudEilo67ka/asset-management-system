package com.asset.entity.ai;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ai_message")
public class AiMessage {
    @TableId(type = IdType.AUTO) private Long messageId;
    private Long sessionId;
    private Long runId;
    private String role;
    private String content;
    private String contentSummary;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createTime;
}
