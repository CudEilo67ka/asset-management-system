package com.asset.dto.sys;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SysDictDTO {
    @NotBlank(message = "字典类型不能为空")
    @Size(max = 50, message = "字典类型不能超过50个字符")
    private String dictType;

    @NotBlank(message = "字典标签不能为空")
    @Size(max = 50, message = "字典标签不能超过50个字符")
    private String dictLabel;

    @NotBlank(message = "字典值不能为空")
    @Size(max = 50, message = "字典值不能超过50个字符")
    private String dictValue;

    private Integer sortOrder;
    private Integer status;
}
