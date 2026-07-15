package com.asset.controller.asset;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.asset.service.asset.AssetImportService;
import com.asset.service.asset.AssetService;
import com.asset.vo.asset.AssetImportResultVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AssetControllerMockMvcTest {
    private AssetImportService importService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        importService = mock(AssetImportService.class);
        AssetController controller = new AssetController(mock(AssetService.class), importService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void should_confirmImport_when_idempotencyHeaderIsPresent() throws Exception {
        AssetImportResultVO result = new AssetImportResultVO();
        result.setBatchId(1L);
        result.setStatus("SUCCEEDED");
        result.setImportedRows(2);
        when(importService.confirm(1L, "import-key-1")).thenReturn(result);

        mockMvc.perform(post("/asset/assets/import/1/confirm")
                .header("Idempotency-Key", "import-key-1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.status").value("SUCCEEDED"))
            .andExpect(jsonPath("$.data.importedRows").value(2));

        verify(importService).confirm(1L, "import-key-1");
    }

    @Test
    void should_returnBadRequest_when_idempotencyHeaderIsMissing() throws Exception {
        mockMvc.perform(post("/asset/assets/import/1/confirm"))
            .andExpect(status().isBadRequest());
    }
}
