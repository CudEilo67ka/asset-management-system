package com.asset.ai.runtime;

import java.util.Map;

public record AiStructuredIntent(String toolName, Map<String, Object> input) {
    public AiStructuredIntent {
        input = input == null ? Map.of() : Map.copyOf(input);
    }
}
