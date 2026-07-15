package com.asset.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.asset.dto.asset.AssetQueryDTO;
import com.asset.service.asset.AssetService;
import com.asset.support.MySqlIntegrationTestSupport;
import com.asset.util.AssetExcelUtils;
import com.asset.vo.asset.AssetVO;
import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.util.List;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;

@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
class AssetExportBoundaryMySqlIT extends MySqlIntegrationTestSupport {
    @Autowired
    private AssetService assetService;

    @Test
    @Sql(scripts = "/sql/v1_1_mysql_export_boundary.sql")
    @Sql(scripts = "/sql/v1_1_mysql_export_boundary_cleanup.sql",
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    void should_exportTenThousandAssetsWithinThirtySeconds() throws Exception {
        AssetQueryDTO query = new AssetQueryDTO();
        query.setAssetCode("MYSQL-BULK-");
        MockHttpServletResponse response = new MockHttpServletResponse();

        long started = System.nanoTime();
        List<AssetVO> assets = assetService.listAssetsForExport(query);
        AssetExcelUtils.writeAssets(assets, response);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);

        assertThat(assets).hasSize(10000);
        assertThat(elapsed).isLessThan(Duration.ofSeconds(30));
        assertThat(response.getContentType())
            .isEqualTo("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(response.getContentAsByteArray()))) {
            assertThat(workbook.getSheetAt(0).getPhysicalNumberOfRows()).isEqualTo(10001);
        }
    }
}
