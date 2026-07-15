package com.asset.vo.sys;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class SysDictVO {
    private Long dictId;
    private String dictType;
    private String dictLabel;
    private String dictValue;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
