package com.asset.dto.sys;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SysConfigDTO {
    @NotBlank(message = "配置值不能为空")
    @Size(max = 500, message = "配置值不能超过500个字符")
    private String configValue;

    @Size(max = 200, message = "配置说明不能超过200个字符")
    private String description;
}
