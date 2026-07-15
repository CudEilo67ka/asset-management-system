package com.asset.entity.sys;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("sys_log_login")
public class SysLogLogin {
    @TableId(type = IdType.AUTO)
    private Long logId;

    private String username;

    private String ipAddress;

    private String userAgent;

    private Integer loginType;

    private Integer status;

    private String failReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

}
