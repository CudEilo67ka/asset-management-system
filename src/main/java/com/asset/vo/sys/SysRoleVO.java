package com.asset.vo.sys;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class SysRoleVO {
    private Long roleId;
    private String roleName;
    private String roleCode;
    private String description;
    private Integer sortOrder;
    private Integer status;
    private List<Long> menuIds;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
