package com.asset.ai.tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.asset.ai.runtime.AiMetrics;
import com.asset.ai.security.AiDataSanitizer;
import com.asset.common.BusinessException;
import com.asset.config.AiProperties;
import com.asset.entity.ai.AiToolCall;
import com.asset.mapper.ai.AiToolCallMapper;
import com.asset.security.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class AiToolRegistryTest {
    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_rejectToolExecution_when_asyncUserLacksAuthority() {
        AiTool tool = tool("asset.search", "asset:asset:list", true);
        AiToolCallMapper mapper = mock(AiToolCallMapper.class);
        authenticate(List.of(new SimpleGrantedAuthority("ai:assistant:use")));
        AiToolRegistry registry = new AiToolRegistry(List.of(tool), mapper, new ObjectMapper(), new AiDataSanitizer(), new AiProperties(), mock(AiMetrics.class));

        assertThatThrownBy(() -> registry.executeModelTool(1L, "asset.search", Map.of()))
            .isInstanceOf(BusinessException.class)
            .extracting("code")
            .isEqualTo(403);
        verify(mapper, never()).insert(any(AiToolCall.class));
    }

    @Test
    void should_executeAndSanitizeAuditSummary_when_authorityIsPresent() {
        AiTool tool = tool("asset.search", "asset:asset:list", true);
        when(tool.execute(any())).thenReturn(Map.of("token", "secret-token", "phone", "13800138000"));
        AiToolCallMapper mapper = mock(AiToolCallMapper.class);
        when(mapper.selectCount(any())).thenReturn(0L);
        authenticate(List.of(new SimpleGrantedAuthority("asset:asset:list")));
        AiMetrics metrics = mock(AiMetrics.class);
        AiToolRegistry registry = new AiToolRegistry(List.of(tool), mapper, new ObjectMapper(), new AiDataSanitizer(), new AiProperties(), metrics);

        AiToolResult result = registry.executeModelTool(1L, "asset.search", Map.of("password", "plain"));

        assertThat(result.data()).isInstanceOf(Map.class);
        var captor = org.mockito.ArgumentCaptor.forClass(AiToolCall.class);
        verify(mapper).updateById(captor.capture());
        assertThat(captor.getValue().getInputSummary()).doesNotContain("plain");
        assertThat(captor.getValue().getOutputSummary()).doesNotContain("secret-token", "13800138000");
        verify(metrics).recordToolCall("asset.search", "SUCCEEDED", captor.getValue().getDurationMs());
    }

    @Test
    void should_rejectExecutionBeforeAuditInsert_when_toolCallLimitIsReached() {
        AiTool tool = tool("asset.search", "asset:asset:list", true);
        AiToolCallMapper mapper = mock(AiToolCallMapper.class);
        when(mapper.selectCount(any())).thenReturn(1L);
        AiProperties properties = new AiProperties();
        properties.setMaxToolCalls(1);
        authenticate(List.of(new SimpleGrantedAuthority("asset:asset:list")));
        AiToolRegistry registry = new AiToolRegistry(List.of(tool), mapper, new ObjectMapper(),
            new AiDataSanitizer(), properties, mock(AiMetrics.class));

        assertThatThrownBy(() -> registry.executeModelTool(1L, "asset.search", Map.of()))
            .isInstanceOf(BusinessException.class)
            .extracting("code")
            .isEqualTo(429);
        verify(mapper, never()).insert(any(AiToolCall.class));
        verify(tool, never()).execute(any());
    }

    @Test
    void should_rejectHiddenTool_when_calledThroughModelRegistry() {
        AiTool tool = tool("apply.executeApproval", "asset:apply:approve", false);
        AiToolCallMapper mapper = mock(AiToolCallMapper.class);
        authenticate(List.of(new SimpleGrantedAuthority("asset:apply:approve")));
        AiToolRegistry registry = new AiToolRegistry(List.of(tool), mapper, new ObjectMapper(), new AiDataSanitizer(), new AiProperties(), mock(AiMetrics.class));

        assertThatThrownBy(() -> registry.executeModelTool(1L, "apply.executeApproval", Map.of()))
            .isInstanceOf(BusinessException.class)
            .extracting("code")
            .isEqualTo(403);
        verify(mapper, never()).insert(any(AiToolCall.class));
    }

    private AiTool tool(String name, String authority, boolean modelVisible) {
        AiToolMetadata metadata = new AiToolMetadata(
            name,
            "测试 Tool",
            Map.of(),
            Map.of(),
            authority,
            ToolRiskLevel.READ,
            AiToolSideEffect.NONE,
            false,
            5,
            AiToolIdempotencyPolicy.READ_ONLY,
            Set.of(),
            modelVisible);
        AiTool tool = mock(AiTool.class);
        when(tool.metadata()).thenReturn(metadata);
        when(tool.name()).thenReturn(name);
        when(tool.requiredAuthority()).thenReturn(authority);
        when(tool.riskLevel()).thenReturn(ToolRiskLevel.READ);
        when(tool.modelVisible()).thenReturn(modelVisible);
        return tool;
    }

    private void authenticate(List<SimpleGrantedAuthority> authorities) {
        LoginUser user = new LoginUser(99L, "tester", "测试用户", authorities);
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }
}
