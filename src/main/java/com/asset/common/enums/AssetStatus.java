package com.asset.common.enums;

import com.asset.common.BusinessException;
import java.util.Arrays;
import lombok.Getter;

@Getter
public enum AssetStatus {
    IN_STOCK(1, "在库"),
    IN_USE(2, "使用中"),
    REPAIRING(3, "维修中"),
    SCRAPPED(4, "已报废"),
    RETURNING(5, "归还中");

    private final int code;
    private final String label;

    AssetStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public static AssetStatus fromCode(Integer code) {
        return Arrays.stream(values()).filter(value -> value.code == code).findFirst()
            .orElseThrow(() -> new BusinessException("未知资产状态"));
    }
}
