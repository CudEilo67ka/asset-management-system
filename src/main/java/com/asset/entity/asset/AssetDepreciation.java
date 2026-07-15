package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_depreciation")
public class AssetDepreciation {
    @TableId(type = IdType.AUTO)
    private Long depreciationId;

    private Long assetId;

    private String period;

    private BigDecimal originalValue;

    private BigDecimal depreciationAmount;

    private BigDecimal accumulatedDepreciation;

    private BigDecimal netValue;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

}
