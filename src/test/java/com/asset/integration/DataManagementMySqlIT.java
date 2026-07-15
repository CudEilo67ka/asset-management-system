package com.asset.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.asset.common.BusinessException;
import com.asset.config.BackupProperties;
import com.asset.entity.sys.SysBackupJob;
import com.asset.mapper.sys.SysBackupJobMapper;
import com.asset.service.impl.BackupJobExecutor;
import com.asset.service.sys.DataManagementService;
import com.asset.support.MySqlIntegrationTestSupport;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.sql.DataSource;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.mock.web.MockHttpServletResponse;

class DataManagementMySqlIT extends MySqlIntegrationTestSupport {
    @Autowired
    private DataManagementService dataManagementService;

    @Autowired
    private SysBackupJobMapper backupJobMapper;

    @Autowired
    private BackupProperties backupProperties;

    @Autowired
    private DataSourceProperties dataSourceProperties;

    @Autowired
    private DataSource dataSource;

    @TempDir
    Path tempDir;

    @Test
    void should_exportExpectedWorkbooks_withoutPasswordColumn() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        dataManagementService.exportData(response);

        assertThat(response.getContentType()).isEqualTo("application/zip");
        Map<String, byte[]> entries = unzip(response.getContentAsByteArray());
        assertThat(entries.keySet()).containsExactlyInAnyOrder(
            "assets.xlsx", "users.xlsx", "departments.xlsx", "categories.xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(entries.get("users.xlsx")))) {
            Row header = workbook.getSheetAt(0).getRow(0);
            assertThat(rowValues(header)).containsExactly("userId", "username", "realName", "deptId", "status");
            assertThat(workbook.getSheetAt(0).getPhysicalNumberOfRows()).isGreaterThan(1);
            for (Row row : workbook.getSheetAt(0)) {
                assertThat(String.join("|", rowValues(row))).doesNotContain("$2a$").doesNotContain("password");
            }
        }
    }

    @Test
    void should_downloadBackup_whenSucceededFileIsInsideConfiguredRoot() throws Exception {
        Path backupRoot = Files.createDirectories(tempDir.resolve("backups"));
        Path backupFile = backupRoot.resolve("mysql-it-success.sql");
        Files.writeString(backupFile, "-- mysql integration backup\nSELECT 1;\n");
        backupProperties.setPath(backupRoot.toString());
        SysBackupJob job = backupJobMapper.selectById(920001L);
        job.setFilePath(backupFile.toString());
        job.setFileSize(Files.size(backupFile));
        backupJobMapper.updateById(job);
        MockHttpServletResponse response = new MockHttpServletResponse();

        dataManagementService.downloadBackup(920001L, response);

        assertThat(response.getContentType()).isEqualTo("application/sql");
        assertThat(response.getContentAsString()).contains("SELECT 1");
        assertThat(response.getHeader("Content-Disposition")).contains("mysql-it-success.sql");
    }

    @Test
    void should_rejectBackupDownload_whenStoredPathEscapesConfiguredRoot() throws Exception {
        Path backupRoot = Files.createDirectories(tempDir.resolve("backups"));
        Path outsideFile = tempDir.resolve("outside.sql");
        Files.writeString(outsideFile, "SELECT 2;");
        backupProperties.setPath(backupRoot.toString());
        SysBackupJob job = backupJobMapper.selectById(920003L);
        job.setFilePath(outsideFile.toString());
        backupJobMapper.updateById(job);

        assertThatThrownBy(() -> dataManagementService.downloadBackup(920003L, new MockHttpServletResponse()))
            .isInstanceOfSatisfying(BusinessException.class, ex -> assertThat(ex.getCode()).isEqualTo(404));
    }

    @Test
    void should_persistFailedStatus_whenMysqldumpExecutableIsMissing() {
        BackupProperties properties = new BackupProperties();
        properties.setPath(tempDir.resolve("backups").toString());
        properties.setMysqldumpPath(tempDir.resolve("missing-mysqldump").toString());
        properties.setTimeoutSeconds(1);
        BackupJobExecutor executor = new BackupJobExecutor(backupJobMapper, properties, dataSourceProperties);

        executor.execute(920002L);

        SysBackupJob job = backupJobMapper.selectById(920002L);
        assertThat(job.getStatus()).isEqualTo("FAILED");
        assertThat(job.getErrorMessage()).isNotBlank();
        assertThat(job.getStartedTime()).isNotNull();
        assertThat(job.getFinishedTime()).isNotNull();
    }

    @Test
    void should_terminateRealMysqldumpAndRemovePartialFile_whenExecutionTimesOut() throws Exception {
        Path backupRoot = tempDir.resolve("timeout-backups");
        BackupProperties properties = new BackupProperties();
        properties.setPath(backupRoot.toString());
        properties.setMysqldumpPath(mysqlDumpPath());
        properties.setTimeoutSeconds(1);
        BackupJobExecutor executor = new BackupJobExecutor(backupJobMapper, properties, mysqlDataSourceProperties("123456"));

        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("LOCK TABLES asset WRITE");
            try {
                executor.execute(920002L);
            } finally {
                statement.execute("UNLOCK TABLES");
            }
        }

        SysBackupJob job = backupJobMapper.selectById(920002L);
        assertThat(job.getStatus()).isEqualTo("FAILED");
        assertThat(job.getErrorMessage()).contains("超时");
        assertThat(job.getFinishedTime()).isNotNull();
        assertThat(backupRoot.resolve(job.getFileName())).doesNotExist();
    }

    @Test
    void should_createRealBackup_whenMysqldumpIsAvailable() throws Exception {
        BackupProperties properties = new BackupProperties();
        properties.setPath(tempDir.resolve("real-backups").toString());
        properties.setMysqldumpPath(mysqlDumpPath());
        properties.setTimeoutSeconds(30);
        BackupJobExecutor executor = new BackupJobExecutor(backupJobMapper, properties, mysqlDataSourceProperties("123456"));

        executor.execute(920002L);

        SysBackupJob job = backupJobMapper.selectById(920002L);
        assertThat(job.getStatus()).isEqualTo("SUCCEEDED");
        assertThat(job.getFilePath()).isNotBlank();
        assertThat(job.getFileSize()).isPositive();
        assertThat(job.getChecksum()).hasSize(64);
        assertThat(Files.readString(Path.of(job.getFilePath()))).contains("MySQL dump");
    }

    @Test
    void should_persistFailedStatus_whenMysqldumpReturnsNonZeroExitCode() {
        BackupProperties properties = new BackupProperties();
        properties.setPath(tempDir.resolve("failed-backups").toString());
        properties.setMysqldumpPath(mysqlDumpPath());
        properties.setTimeoutSeconds(30);
        BackupJobExecutor executor = new BackupJobExecutor(backupJobMapper, properties, mysqlDataSourceProperties("wrong-password"));

        executor.execute(920002L);

        SysBackupJob job = backupJobMapper.selectById(920002L);
        assertThat(job.getStatus()).isEqualTo("FAILED");
        assertThat(job.getErrorMessage()).contains("退出码");
        assertThat(job.getFinishedTime()).isNotNull();
    }

    private Map<String, byte[]> unzip(byte[] content) throws Exception {
        Map<String, byte[]> entries = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(content))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.put(entry.getName(), zip.readAllBytes());
            }
        }
        return entries;
    }

    private java.util.List<String> rowValues(Row row) {
        java.util.List<String> values = new java.util.ArrayList<>();
        row.forEach(cell -> values.add(cell.toString()));
        return values;
    }

    private DataSourceProperties mysqlDataSourceProperties(String password) {
        DataSourceProperties properties = new DataSourceProperties();
        properties.setUrl(dataSourceProperties.getUrl());
        properties.setUsername(dataSourceProperties.getUsername());
        properties.setPassword(password);
        return properties;
    }

    private String mysqlDumpPath() {
        return System.getenv().getOrDefault("MYSQLDUMP_TEST_PATH", "mysqldump");
    }
}
