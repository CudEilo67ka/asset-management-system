package com.asset.vo.ai;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AiMessageVO {
    private Long messageId;
    private Long runId;
    private String role;
    private String content;
    private LocalDateTime createTime;
}
