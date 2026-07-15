package com.asset.ai.runtime;

import com.asset.entity.ai.AiRunEvent;
import com.asset.mapper.ai.AiRunEventMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
@RequiredArgsConstructor
public class AiRunEventPublisher {
    private static final Set<String> TERMINAL_EVENTS = Set.of("run.completed", "run.failed", "run.cancelled");

    private final AiRunEventMapper eventMapper;
    private final ObjectMapper objectMapper;
    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public synchronized AiRunEvent publish(Long runId, String eventType, Object data) {
        AiRunEvent event = new AiRunEvent();
        event.setRunId(runId);
        Long eventCount = eventMapper.selectCount(new LambdaQueryWrapper<AiRunEvent>().eq(AiRunEvent::getRunId, runId));
        event.setSequenceNo(Math.toIntExact(eventCount + 1));
        event.setEventType(eventType);
        event.setEventData(json(data));
        eventMapper.insert(event);
        for (SseEmitter emitter : emitters.getOrDefault(runId, List.of())) {
            try {
                emitter.send(SseEmitter.event().id(String.valueOf(event.getSequenceNo())).name(eventType).data(read(event.getEventData())));
            } catch (IOException ex) {
                emitter.complete();
                emitters.getOrDefault(runId, List.of()).remove(emitter);
            }
        }
        if (TERMINAL_EVENTS.contains(eventType)) {
            complete(runId);
        }
        return event;
    }

    public synchronized SseEmitter subscribe(Long runId) {
        SseEmitter emitter = new SseEmitter(65_000L);
        emitters.computeIfAbsent(runId, key -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> remove(runId, emitter));
        emitter.onTimeout(() -> remove(runId, emitter));
        List<AiRunEvent> history = events(runId);
        try {
            for (AiRunEvent event : history) {
                emitter.send(SseEmitter.event().id(String.valueOf(event.getSequenceNo()))
                    .name(event.getEventType()).data(read(event.getEventData())));
            }
            if (history.stream().anyMatch(event -> TERMINAL_EVENTS.contains(event.getEventType()))) {
                remove(runId, emitter);
                emitter.complete();
            }
        } catch (IOException ex) {
            remove(runId, emitter);
            emitter.completeWithError(ex);
        }
        return emitter;
    }

    public List<AiRunEvent> events(Long runId) {
        return eventMapper.selectList(new LambdaQueryWrapper<AiRunEvent>()
            .eq(AiRunEvent::getRunId, runId).orderByAsc(AiRunEvent::getSequenceNo));
    }

    public void complete(Long runId) {
        List<SseEmitter> values = emitters.remove(runId);
        for (SseEmitter emitter : values == null ? List.<SseEmitter>of() : values) {
            emitter.complete();
        }
    }

    private void remove(Long runId, SseEmitter emitter) {
        List<SseEmitter> values = emitters.get(runId);
        if (values != null) values.remove(emitter);
    }

    private String json(Object value) {
        try { return objectMapper.writeValueAsString(value == null ? Map.of() : value); }
        catch (Exception ex) { return "{}"; }
    }

    private Object read(String value) {
        try { return objectMapper.readValue(value, new TypeReference<Map<String, Object>>() {}); }
        catch (Exception ex) { return value; }
    }
}
