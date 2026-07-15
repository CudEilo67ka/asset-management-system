package com.asset.ai.tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AiDecisionSupportTest {
    private static final AiEvidence EVIDENCE = new AiEvidence(
        "RULE_CHECK", "asset", "1", "ASSET_EXISTS", "资产存在", "可继续分析");

    @Test
    void should_rejectConfidenceOutsideServerContract() {
        assertThatThrownBy(() -> new AiDecisionSupport(
            List.of(EVIDENCE), 101, List.of(), List.of(), false, List.of()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("0 至 100");
    }

    @Test
    void should_publishStructuredEvidenceAndConfidenceSchema() {
        Map<String, Object> properties = AiToolSchemas.decisionSupportProperties();

        assertThat(properties.get("confidence")).isEqualTo(Map.of(
            "type", "integer", "description", "服务端规则生成或校验的置信度",
            "minimum", 0, "maximum", 100));
        assertThat(properties.get("evidence")).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
            .containsKey("items");
    }

    @Test
    void should_enrichToolOutputWithControlledDecisionFields() {
        AiDecisionSupport support = new AiDecisionSupport(
            List.of(EVIDENCE), 90, List.of("风险"), List.of(), true, List.of("人工复核"));

        Map<String, Object> result = support.enrich(Map.of("applyId", 10L));

        assertThat(result).containsEntry("applyId", 10L)
            .containsEntry("confidence", 90)
            .containsEntry("requiresHumanAction", true);
        assertThat(result.get("evidence")).isEqualTo(List.of(EVIDENCE));
        assertThatThrownBy(() -> result.put("confidence", 20))
            .isInstanceOf(UnsupportedOperationException.class);
    }
}
