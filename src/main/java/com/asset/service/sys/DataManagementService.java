package com.asset.service.sys;

import com.asset.vo.sys.BackupJobVO;
import jakarta.servlet.http.HttpServletResponse;

public interface DataManagementService {
    BackupJobVO createBackup();
    BackupJobVO getBackup(Long jobId);
    void downloadBackup(Long jobId, HttpServletResponse response);
    void deleteBackup(Long jobId);
    void exportData(HttpServletResponse response);
}
