package com.asset.controller.admin;

import com.asset.common.Result;
import com.asset.annotation.OperationLog;
import com.asset.service.sys.DataManagementService;
import com.asset.vo.sys.BackupJobVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/data")
public class DataController {
    private final DataManagementService dataManagementService;

    @Operation(summary = "数据备份")
    @OperationLog(module = "数据管理", operation = "创建数据库备份", target = "sys_backup_job")
    @PreAuthorize("hasAuthority('admin:data:backup')")
    @PostMapping("/backup")
    public Result<BackupJobVO> backup() {
        return Result.ok(dataManagementService.createBackup());
    }

    @Operation(summary = "查询备份状态")
    @PreAuthorize("hasAuthority('admin:data:backup')")
    @GetMapping("/backup/{id}")
    public Result<BackupJobVO> backupDetail(@PathVariable Long id) {
        return Result.ok(dataManagementService.getBackup(id));
    }

    @Operation(summary = "下载备份文件")
    @PreAuthorize("hasAuthority('admin:data:backup')")
    @GetMapping("/backup/{id}/download")
    public void downloadBackup(@PathVariable Long id, HttpServletResponse response) {
        dataManagementService.downloadBackup(id, response);
    }

    @Operation(summary = "删除备份")
    @OperationLog(module = "数据管理", operation = "删除数据库备份", target = "sys_backup_job")
    @PreAuthorize("hasAuthority('admin:data:backup')")
    @DeleteMapping("/backup/{id}")
    public Result<Void> deleteBackup(@PathVariable Long id) {
        dataManagementService.deleteBackup(id);
        return Result.ok();
    }

    @Operation(summary = "数据导出")
    @PreAuthorize("hasAuthority('admin:data:export')")
    @GetMapping("/export")
    public void export(HttpServletResponse response) {
        dataManagementService.exportData(response);
    }
}
