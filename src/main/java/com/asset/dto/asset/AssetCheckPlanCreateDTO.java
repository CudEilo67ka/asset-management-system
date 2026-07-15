package com.asset.dto.asset;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Data;

@Data
public class AssetCheckPlanCreateDTO {
    @NotBlank(message = "计划名称不能为空")
    private String planName;

    @NotNull(message = "盘点类型不能为空")
    private Integer planType;

    private Long categoryId;
    private Long deptId;

    @NotNull(message = "截止日期不能为空")
    private LocalDate deadline;

    private String checkUserIds;
}
