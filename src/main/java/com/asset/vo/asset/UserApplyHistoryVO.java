package com.asset.vo.asset;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class UserApplyHistoryVO {
    private Long id;
    private String type;
    private String no;
    private Long assetId;
    private String assetName;
    private String assetCode;
    private String title;
    private String reason;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
