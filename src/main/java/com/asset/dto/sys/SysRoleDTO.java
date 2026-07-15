package com.asset.dto.sys;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

@Data
public class SysRoleDTO {
    @NotBlank(message = "角色名称不能为空")
    @Size(max = 30, message = "角色名称不能超过30个字符")
    private String roleName;

    @NotBlank(message = "角色编码不能为空")
    @Size(max = 30, message = "角色编码不能超过30个字符")
    private String roleCode;

    @Size(max = 200, message = "角色描述不能超过200个字符")
    private String description;

    private Integer sortOrder;

    private Integer status;

    private List<Long> menuIds;
}
