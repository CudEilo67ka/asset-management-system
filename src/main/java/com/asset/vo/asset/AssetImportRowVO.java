package com.asset.vo.asset;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssetImportRowVO {
    private Integer rowNo;
    private String status;
    private Map<String, Object> data;
    private List<String> errors;
}
