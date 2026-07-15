package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.entity.asset.AssetEvent;
import com.asset.entity.sys.SysOutboxEvent;
import com.asset.mapper.asset.AssetEventMapper;
import com.asset.mapper.sys.SysOutboxEventMapper;
import com.asset.service.asset.AssetEventService;
import com.asset.util.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AssetEventServiceImpl implements AssetEventService {
    private final AssetEventMapper assetEventMapper;
    private final SysOutboxEventMapper outboxEventMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void recordStatusChange(Long assetId, String eventType, String sourceType, Long sourceId,
                                   Integer beforeStatus, Integer afterStatus, Map<String, Object> data) {
        AssetEvent event = new AssetEvent();
        event.setAssetId(assetId);
        event.setEventType(eventType);
        event.setSourceType(sourceType);
        event.setSourceId(sourceId);
        event.setBeforeStatus(beforeStatus);
        event.setAfterStatus(afterStatus);
        event.setOperatorId(currentUserId());
        event.setEventData(json(data));
        assetEventMapper.insert(event);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventId", event.getEventId());
        payload.put("assetId", assetId);
        payload.put("sourceType", sourceType);
        payload.put("sourceId", sourceId);
        payload.put("beforeStatus", beforeStatus);
        payload.put("afterStatus", afterStatus);
        payload.put("data", data == null ? Map.of() : data);
        SysOutboxEvent outbox = new SysOutboxEvent();
        outbox.setEventKey(UUID.randomUUID().toString());
        outbox.setAggregateType("asset");
        outbox.setAggregateId(String.valueOf(assetId));
        outbox.setEventType(eventType);
        outbox.setEventVersion(1);
        outbox.setPayload(json(payload));
        outbox.setStatus("PENDING");
        outbox.setRetryCount(0);
        outboxEventMapper.insert(outbox);
    }

    private Long currentUserId() {
        try { return SecurityUtils.currentUserId(); } catch (Exception ex) { return null; }
    }

    private String json(Object value) {
        try { return objectMapper.writeValueAsString(value == null ? Map.of() : value); }
        catch (Exception ex) { throw new BusinessException(500, "业务事件序列化失败"); }
    }
}
