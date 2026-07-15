package com.asset.dto.sys;

import lombok.Data;

@Data
public class SysLogOperationQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String username;
    private String operation;
    private String keyword;
    private String startTime;
    private String endTime;
}
