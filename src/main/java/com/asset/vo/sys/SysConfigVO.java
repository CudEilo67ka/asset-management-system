package com.asset.vo.sys;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class SysConfigVO {
    private Long configId;
    private String configKey;
    private String configValue;
    private String description;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
