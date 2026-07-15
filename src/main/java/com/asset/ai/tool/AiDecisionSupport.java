package com.asset.ai.tool;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record AiDecisionSupport(
    List<AiEvidence> evidence,
    int confidence,
    List<String> risks,
    List<String> warnings,
    boolean requiresHumanAction,
    List<String> humanActions
) {
    public AiDecisionSupport {
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
        risks = risks == null ? List.of() : List.copyOf(risks);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
        humanActions = humanActions == null ? List.of() : List.copyOf(humanActions);
        if (evidence.isEmpty()) {
            throw new IllegalArgumentException("决策支持结果必须包含服务端证据");
        }
        if (confidence < 0 || confidence > 100) {
            throw new IllegalArgumentException("置信度必须为 0 至 100 的整数");
        }
        if (requiresHumanAction && humanActions.isEmpty()) {
            throw new IllegalArgumentException("需要人工操作时必须提供人工操作说明");
        }
    }

    public Map<String, Object> enrich(Map<String, Object> result) {
        Map<String, Object> output = new LinkedHashMap<>();
        if (result != null) {
            output.putAll(result);
        }
        output.put("evidence", evidence);
        output.put("confidence", confidence);
        output.put("risks", risks);
        output.put("warnings", warnings);
        output.put("requiresHumanAction", requiresHumanAction);
        output.put("humanActions", humanActions);
        return Collections.unmodifiableMap(output);
    }
}
