package com.asset.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "asset.jwt")
public class JwtProperties {
    private String secret;

    private Long expireHours = 2L;
}
