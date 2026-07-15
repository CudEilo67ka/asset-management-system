package com.asset.dto.sys;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

@Data
public class SysUserCreateDTO {
    @NotBlank
    @Size(min = 4, max = 20)
    private String username;

    @NotBlank
    @Size(min = 8)
    private String password;

    @NotBlank
    private String realName;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$")
    private String phone;

    private String email;
    private Long deptId;
    private List<Long> roleIds;
}
