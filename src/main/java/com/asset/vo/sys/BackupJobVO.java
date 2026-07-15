package com.asset.vo.sys;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class BackupJobVO {
    private Long jobId;
    private String jobNo;
    private String status;
    private String fileName;
    private Long fileSize;
    private String checksum;
    private String errorMessage;
    private LocalDateTime startedTime;
    private LocalDateTime finishedTime;
    private LocalDateTime createTime;
}
