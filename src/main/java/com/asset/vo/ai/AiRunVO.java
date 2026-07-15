package com.asset.vo.ai;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AiRunVO {
    private Long runId;
    private String runNo;
    private Long sessionId;
    private String model;
    private String status;
    private Integer inputTokens;
    private Integer outputTokens;
    private Long durationMs;
    private String errorCode;
    private String errorMessage;
    private LocalDateTime startedTime;
    private LocalDateTime finishedTime;
    private LocalDateTime createTime;
}
