package com.asset.entity.asset;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("asset_apply_item")
public class AssetApplyItem {
    @TableId(type = IdType.AUTO)
    private Long itemId;
    private Long applyId;
    private Long assetId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
