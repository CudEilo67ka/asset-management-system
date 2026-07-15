package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_import_row")
public class AssetImportRow {
    @TableId(type = IdType.AUTO)
    private Long rowId;
    private Long batchId;
    private Integer rowNo;
    private String rawData;
    private String normalizedData;
    private String errorData;
    private String status;
    private Long assetId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
