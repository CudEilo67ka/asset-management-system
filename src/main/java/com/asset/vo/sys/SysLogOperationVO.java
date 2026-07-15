package com.asset.vo.sys;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class SysLogOperationVO {
    private Long logId;
    private Long userId;
    private String username;
    private String operation;
    private String module;
    private String target;
    private Long targetId;
    private String requestMethod;
    private String requestUrl;
    private String requestParams;
    private String responseResult;
    private String ipAddress;
    private Integer executionTime;
    private Integer status;
    private String errorMsg;
    private LocalDateTime createTime;
}
