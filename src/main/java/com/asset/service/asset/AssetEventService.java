package com.asset.service.asset;

import java.util.Map;

public interface AssetEventService {
    void recordStatusChange(Long assetId, String eventType, String sourceType, Long sourceId,
                            Integer beforeStatus, Integer afterStatus, Map<String, Object> data);
}
