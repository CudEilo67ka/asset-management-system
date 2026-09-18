package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.port.OutboxEventPort;
import com.asset.entity.sys.SysOutboxEvent;
import com.asset.mapper.sys.SysOutboxEventMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SysOutboxEventPortAdapter implements OutboxEventPort {
    private final SysOutboxEventMapper outboxEventMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(String eventKey, String aggregateType, String aggregateId, String eventType,
                        Integer eventVersion, Object payload) {
        SysOutboxEvent outbox = new SysOutboxEvent();
        outbox.setEventKey(eventKey);
        outbox.setAggregateType(aggregateType);
        outbox.setAggregateId(aggregateId);
        outbox.setEventType(eventType);
        outbox.setEventVersion(eventVersion);
        outbox.setPayload(toJson(payload));
        outbox.setStatus("PENDING");
        outbox.setRetryCount(0);
        outboxEventMapper.insert(outbox);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new BusinessException(500, "业务事件序列化失败");
        }
    }
}