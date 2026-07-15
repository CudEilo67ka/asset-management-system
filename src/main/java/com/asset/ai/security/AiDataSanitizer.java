package com.asset.ai.security;

import org.springframework.stereotype.Component;

@Component
public class AiDataSanitizer {
    public String sanitizeText(String value) {
        if (value == null) return null;
        return value
            .replaceAll("(?i)(\"?(?:api[_-]?key|token|password|secret)\"?\\s*:\\s*\")[^\"]*(\")", "$1***$2")
            .replaceAll("(?i)Bearer\\s+[A-Za-z0-9._\\-]+", "Bearer ***")
            .replaceAll("(?i)(api[_-]?key|token|password|secret)\\s*[:=]\\s*\\S+", "$1=***")
            .replaceAll("(?<!\\d)1[3-9]\\d{9}(?!\\d)", "***PHONE***");
    }
}
