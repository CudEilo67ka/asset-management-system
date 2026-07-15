package com.asset.dto.asset;

import lombok.Data;

@Data
public class UserApplyHistoryQueryDTO {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String keyword;
    private String applyType;
    private Integer status;
}
