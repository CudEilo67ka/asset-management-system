package com.asset.entity.ai;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ai_session")
public class AiSession {
    @TableId(type = IdType.AUTO) private Long sessionId;
    private String sessionNo;
    private Long userId;
    private String title;
    private String status;
    private String contextSummary;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updateTime;
}
