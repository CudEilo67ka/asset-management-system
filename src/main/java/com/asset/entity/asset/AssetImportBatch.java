package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_import_batch")
public class AssetImportBatch {
    @TableId(type = IdType.AUTO)
    private Long batchId;
    private String batchNo;
    private Long userId;
    private String originalFileName;
    private String storedFilePath;
    private String fileHash;
    private String status;
    private Integer totalRows;
    private Integer validRows;
    private Integer errorRows;
    private Integer importedRows;
    private String idempotencyKey;
    private String resultMessage;
    private LocalDateTime expireTime;
    @Version
    private Integer version;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
