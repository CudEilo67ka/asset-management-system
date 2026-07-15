package com.asset.ai.model;

import com.asset.common.BusinessException;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "asset.ai.provider", havingValue = "disabled", matchIfMissing = true)
public class DisabledAiModelGateway implements AiModelGateway {
    @Override
    public AiModelResponse complete(List<AiPromptMessage> messages) {
        throw new BusinessException(503, "AI 能力未启用");
    }

    @Override
    public String modelName() {
        return "disabled";
    }
}
