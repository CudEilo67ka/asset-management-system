package com.asset.dto.sys;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import lombok.Data;

@Data
public class SysUserUpdateDTO {
    @NotBlank
    private String realName;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$")
    private String phone;

    private String email;
    private Long deptId;
    private List<Long> roleIds;
}
