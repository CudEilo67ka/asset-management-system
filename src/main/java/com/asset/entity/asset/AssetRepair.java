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
@TableName("asset_repair")
public class AssetRepair {
    @TableId(type = IdType.AUTO)
    private Long repairId;

    private String repairNo;

    private Long assetId;

    private Long userId;

    private String faultDesc;

    private String faultImages;

    private Integer status;

    private String repairUser;

    private String repairDesc;

    private BigDecimal repairCost;

    private LocalDateTime completeTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

}
