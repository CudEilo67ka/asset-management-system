package com.asset.controller.ai;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.asset.ai.tool.AiToolRegistry;
import com.asset.service.ai.AiAssistantService;
import com.asset.vo.ai.AiPlanVO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AiAssistantControllerMockMvcTest {
    private AiAssistantService assistantService;
    private AiToolRegistry toolRegistry;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        assistantService = mock(AiAssistantService.class);
        toolRegistry = mock(AiToolRegistry.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AiAssistantController(assistantService, toolRegistry)).build();
    }

    @Test
    void should_cancelRun_usingDocumentedEndpoint() throws Exception {
        mockMvc.perform(post("/ai/runs/12/cancel"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        verify(assistantService).cancelRun(12L);
    }

    @Test
    void should_confirmPlan_usingDocumentedEndpoint() throws Exception {
        AiPlanVO plan = new AiPlanVO();
        plan.setPlanId(21L);
        plan.setStatus("SUCCEEDED");
        when(assistantService.confirmPlan(21L)).thenReturn(plan);

        mockMvc.perform(post("/ai/plans/21/confirm"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.planId").value(21))
            .andExpect(jsonPath("$.data.status").value("SUCCEEDED"));
    }

    @Test
    void should_returnToolDefinitions_usingDocumentedEndpoint() throws Exception {
        when(toolRegistry.definitions()).thenReturn(List.of(Map.of(
            "name", "asset.search",
            "riskLevel", "READ",
            "requiredAuthority", "asset:asset:list")));

        mockMvc.perform(get("/ai/tools"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].name").value("asset.search"))
            .andExpect(jsonPath("$.data[0].requiredAuthority").value("asset:asset:list"));
    }
}
