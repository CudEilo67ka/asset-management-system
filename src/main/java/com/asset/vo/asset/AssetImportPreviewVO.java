package com.asset.vo.asset;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class AssetImportPreviewVO {
    private Long batchId;
    private String batchNo;
    private String status;
    private Integer totalRows;
    private Integer validRows;
    private Integer errorRows;
    private LocalDateTime expireTime;
    private List<AssetImportRowVO> rows;
}
