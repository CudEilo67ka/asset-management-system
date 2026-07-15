package com.asset.dto.asset;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AssetCategoryDTO {
    private Long parentId;

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称不能超过50个字符")
    private String categoryName;

    @NotBlank(message = "分类编码不能为空")
    @Size(max = 20, message = "分类编码不能超过20个字符")
    private String categoryCode;

    private Integer sortOrder;
    private Integer status;
}
