package com.asset.entity.sys;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("sys_backup_job")
public class SysBackupJob {
    @TableId(type = IdType.AUTO)
    private Long jobId;
    private String jobNo;
    private Long userId;
    private String status;
    private String fileName;
    private String filePath;
    private Long fileSize;
    private String checksum;
    private String errorMessage;
    private LocalDateTime startedTime;
    private LocalDateTime finishedTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
