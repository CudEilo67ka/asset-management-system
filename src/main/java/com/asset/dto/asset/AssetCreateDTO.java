package com.asset.dto.asset;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class AssetCreateDTO {
    private String assetCode;
    private String assetName;
    private Long categoryId;
    private String brand;
    private String model;
    private String spec;
    private String unit;
    private Integer quantity = 1;
    private BigDecimal unitPrice;
    private LocalDate purchaseDate;
    private Long deptId;
    private String location;
    private Long userId;
    private LocalDate warrantyEnd;
    private String supplier;
    private Integer depreciationMethod;
    private BigDecimal originalValue;
    private Integer usefulLife;
    private BigDecimal salvageRate;
    private String remark;
}
