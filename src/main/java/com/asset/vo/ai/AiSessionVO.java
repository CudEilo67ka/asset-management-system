package com.asset.vo.ai;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AiSessionVO {
    private Long sessionId;
    private String sessionNo;
    private String title;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
