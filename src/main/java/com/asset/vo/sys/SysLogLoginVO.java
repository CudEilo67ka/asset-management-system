package com.asset.vo.sys;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class SysLogLoginVO {
    private Long logId;
    private String username;
    private String ipAddress;
    private String userAgent;
    private Integer loginType;
    private Integer status;
    private String failReason;
    private LocalDateTime createTime;
}
