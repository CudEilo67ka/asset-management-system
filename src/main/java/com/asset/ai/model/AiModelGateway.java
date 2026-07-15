package com.asset.ai.model;

import java.util.List;

public interface AiModelGateway {
    AiModelResponse complete(List<AiPromptMessage> messages);
    String modelName();
}
