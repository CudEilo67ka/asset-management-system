package com.asset.ai.model;

import com.asset.common.BusinessException;
import lombok.Getter;

@Getter
public class AiModelException extends BusinessException {
    private final String failureType;

    public AiModelException(Integer code, String failureType, String message) {
        super(code, message);
        this.failureType = failureType;
    }
}