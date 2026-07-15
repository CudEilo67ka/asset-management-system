package com.asset.vo.ai;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AiPlanVO {
    private Long planId;
    private String planNo;
    private Long runId;
    private String planType;
    private String riskLevel;
    private String status;
    private String planData;
    private LocalDateTime expireTime;
    private LocalDateTime executedTime;
    private LocalDateTime createTime;
}
