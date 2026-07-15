package com.asset.vo.sys;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class SysDeptVO {
    private Long deptId;
    private Long parentId;
    private String deptName;
    private String deptCode;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<SysDeptVO> children = new ArrayList<>();
}
