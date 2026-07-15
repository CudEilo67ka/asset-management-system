package com.asset.dto.sys;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SysUserStatusDTO {
    @NotNull
    private Integer status;
}
