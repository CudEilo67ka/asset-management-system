package com.asset.util;

import com.asset.common.BusinessException;

public final class NotImplemented {
    private NotImplemented() {
    }

    public static BusinessException exception() {
        return new BusinessException(501, "功能暂未实现");
    }
}
