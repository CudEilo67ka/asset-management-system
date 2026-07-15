package com.asset.vo.sys;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class SysUserVO {
    private Long userId;
    private String username;
    private String realName;
    private String phone;
    private String email;
    private Long deptId;
    private String deptName;
    private List<Long> roleIds;
    private String roleNames;
    private Integer status;
    private LocalDateTime loginTime;
    private LocalDateTime createTime;
}
