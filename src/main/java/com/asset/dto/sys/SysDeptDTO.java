package com.asset.dto.sys;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SysDeptDTO {
    private Long parentId;

    @NotBlank(message = "部门名称不能为空")
    @Size(max = 50, message = "部门名称不能超过50个字符")
    private String deptName;

    @NotBlank(message = "部门编码不能为空")
    @Size(max = 20, message = "部门编码不能超过20个字符")
    private String deptCode;

    private Integer sortOrder;
    private Integer status;
}
