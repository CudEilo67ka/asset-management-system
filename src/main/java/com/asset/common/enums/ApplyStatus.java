package com.asset.common.enums;

import lombok.Getter;

@Getter
public enum ApplyStatus {
    PENDING(1), ASSIGNED(2), REJECTED(3), CANCELLED(4);

    private final int code;

    ApplyStatus(int code) {
        this.code = code;
    }
}
