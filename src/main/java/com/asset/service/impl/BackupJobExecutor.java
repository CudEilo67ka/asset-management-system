package com.asset.service.impl;

import com.asset.config.BackupProperties;
import com.asset.entity.sys.SysBackupJob;
import com.asset.mapper.sys.SysBackupJobMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BackupJobExecutor {
    private final SysBackupJobMapper jobMapper;
    private final BackupProperties properties;
    private final DataSourceProperties dataSourceProperties;

    @Async("applicationTaskExecutor")
    public void execute(Long jobId) {
        SysBackupJob job = jobMapper.selectById(jobId);
        if (job == null) return;
        job.setStatus("RUNNING");
        job.setStartedTime(LocalDateTime.now());
        jobMapper.updateById(job);
        Path output = null;
        try {
            Path dir = Path.of(properties.getPath()).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            output = dir.resolve(job.getFileName()).normalize();
            if (!output.startsWith(dir)) throw new IllegalStateException("非法备份路径");
            DatabaseLocation location = DatabaseLocation.parse(dataSourceProperties.getUrl());
            ProcessBuilder builder = new ProcessBuilder(properties.getMysqldumpPath(),
                "--host=" + location.host(), "--port=" + location.port(),
                "--user=" + dataSourceProperties.getUsername(), "--single-transaction", "--routines",
                "--events", "--default-character-set=utf8mb4", "--result-file=" + output, location.database());
            if (dataSourceProperties.getPassword() != null) builder.environment().put("MYSQL_PWD", dataSourceProperties.getPassword());
            builder.redirectErrorStream(true);
            Process process = builder.start();
            boolean finished = process.waitFor(properties.getTimeoutSeconds(), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
                throw new IllegalStateException("备份执行超时");
            }
            if (process.exitValue() != 0 || !Files.exists(output) || Files.size(output) == 0) {
                throw new IllegalStateException("mysqldump 执行失败，退出码 " + process.exitValue());
            }
            job.setStatus("SUCCEEDED");
            job.setFilePath(output.toString());
            job.setFileSize(Files.size(output));
            job.setChecksum(sha256(output));
        } catch (Exception ex) {
            log.error("Database backup failed: {}", job.getJobNo(), ex);
            deletePartialFile(output, job.getJobNo());
            job.setStatus("FAILED");
            job.setErrorMessage(limit(ex.getMessage(), 500));
        }
        job.setFinishedTime(LocalDateTime.now());
        jobMapper.updateById(job);
    }

    private void deletePartialFile(Path output, String jobNo) {
        if (output == null) return;
        IOException lastFailure = null;
        for (int attempt = 0; attempt < 50; attempt++) {
            try {
                Files.deleteIfExists(output);
                return;
            } catch (IOException cleanupException) {
                lastFailure = cleanupException;
                try {
                    Thread.sleep(100);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    log.warn("Interrupted while deleting partial backup file: {}", jobNo, interruptedException);
                    return;
                }
            }
        }
        log.warn("Failed to delete partial backup file: {}", jobNo, lastFailure);
    }

    private String sha256(Path path) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (java.io.InputStream input = Files.newInputStream(path)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) > 0) digest.update(buffer, 0, read);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private String limit(String value, int length) {
        if (value == null || value.length() <= length) return value;
        return value.substring(0, length);
    }

    private record DatabaseLocation(String host, int port, String database) {
        private static DatabaseLocation parse(String jdbcUrl) {
            if (jdbcUrl == null || !jdbcUrl.startsWith("jdbc:mysql://")) throw new IllegalStateException("仅支持 MySQL 备份");
            String value = jdbcUrl.substring("jdbc:mysql://".length());
            int slash = value.indexOf('/');
            String hostPort = value.substring(0, slash);
            String database = value.substring(slash + 1).split("\\?")[0];
            String[] parts = hostPort.split(":", 2);
            return new DatabaseLocation(parts[0], parts.length > 1 ? Integer.parseInt(parts[1]) : 3306, database);
        }
    }
}
