package com.asset.common.port;

public interface OutboxEventPort {
    void publish(String eventKey, String aggregateType, String aggregateId, String eventType,
                Integer eventVersion, Object payload);
}