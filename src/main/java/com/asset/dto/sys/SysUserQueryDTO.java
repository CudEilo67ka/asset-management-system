package com.asset.dto.sys;

import lombok.Data;

@Data
public class SysUserQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String username;
    private String realName;
    private String keyword;
    private Long deptId;
    private Integer status;
}
