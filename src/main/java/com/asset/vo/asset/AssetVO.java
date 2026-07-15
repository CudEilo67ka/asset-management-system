package com.asset.vo.asset;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AssetVO {
    private Long assetId;
    private String assetCode;
    private String assetName;
    private Long categoryId;
    private String categoryName;
    private String brand;
    private String model;
    private String spec;
    private String unit;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private LocalDate purchaseDate;
    private Long deptId;
    private String deptName;
    private String location;
    private Long userId;
    private String userName;
    private LocalDate warrantyEnd;
    private String supplier;
    private Integer status;
    private Integer depreciationMethod;
    private BigDecimal originalValue;
    private Integer usefulLife;
    private BigDecimal salvageRate;
    private BigDecimal accumulatedDepreciation;
    private String remark;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
