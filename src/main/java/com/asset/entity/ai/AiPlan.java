package com.asset.entity.ai;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ai_plan")
public class AiPlan {
    @TableId(type = IdType.AUTO) private Long planId;
    private String planNo;
    private Long runId;
    private Long userId;
    private String planType;
    private String riskLevel;
    private String status;
    private String planData;
    private String dataVersions;
    private String idempotencyKey;
    private LocalDateTime expireTime;
    private LocalDateTime executedTime;
    @Version private Integer version;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updateTime;
}
