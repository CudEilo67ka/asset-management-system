package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset")
public class Asset {
    @TableId(type = IdType.AUTO)
    private Long assetId;

    private String assetCode;

    private String assetName;

    private Long categoryId;

    private String brand;

    private String model;

    private String spec;

    private String unit;

    private Integer quantity;

    private BigDecimal unitPrice;

    private BigDecimal totalPrice;

    private LocalDate purchaseDate;

    private Long deptId;

    private String location;

    private Long userId;

    private LocalDate warrantyEnd;

    private String supplier;

    private Integer status;

    private Integer depreciationMethod;

    private BigDecimal originalValue;

    private Integer usefulLife;

    private BigDecimal salvageRate;

    private BigDecimal accumulatedDepreciation;

    private String remark;

    @Version
    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

}
