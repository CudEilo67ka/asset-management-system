package com.asset.dto.asset;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class AssetDepreciationCalculateDTO {
    @NotBlank(message = "折旧期间不能为空")
    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "折旧期间格式应为YYYY-MM")
    private String period;
}
