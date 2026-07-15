package com.asset.service.asset;

import com.asset.common.PageResult;
import java.util.Map;

public interface AssetReportService {
    Map<String, Object> overview();

    PageResult<Map<String, Object>> category();

    PageResult<Map<String, Object>> dept();

    PageResult<Map<String, Object>> changes(String startDate, String endDate);

    PageResult<Map<String, Object>> depreciation();

    PageResult<Map<String, Object>> repair();
}
