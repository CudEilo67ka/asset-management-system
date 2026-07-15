package com.asset.dto.sys;

import lombok.Data;

@Data
public class SysLogLoginQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String username;
    private Integer status;
    private String startTime;
    private String endTime;
}
