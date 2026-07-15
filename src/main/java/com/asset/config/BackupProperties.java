package com.asset.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "asset.backup")
public class BackupProperties {
    private String path = "backups";
    private String mysqldumpPath = "mysqldump";
    private int timeoutSeconds = 120;
}
