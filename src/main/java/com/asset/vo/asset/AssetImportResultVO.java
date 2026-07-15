package com.asset.vo.asset;

import lombok.Data;

@Data
public class AssetImportResultVO {
    private Long batchId;
    private String batchNo;
    private String status;
    private Integer totalRows;
    private Integer validRows;
    private Integer errorRows;
    private Integer importedRows;
    private String message;
}
