package com.asset.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "asset.ai")
public class AiProperties {
    private boolean enabled;
    private String provider = "disabled";
    private String baseUrl;
    private String apiKey;
    private String model = "deepseek-chat";
    private int timeoutSeconds = 60;
    private int maxOutputTokens = 2048;
    private int maxToolCalls = 8;
    private int maxConcurrentRuns = 4;
    private int sessionMessageLimit = 50;
    private int rateLimitPerMinute = 20;
}
