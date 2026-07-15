package com.asset.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.asset.dto.asset.AssetApplyQueryDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetImportBatch;
import com.asset.entity.asset.AssetImportRow;
import com.asset.mapper.asset.AssetImportBatchMapper;
import com.asset.mapper.asset.AssetImportRowMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetImportService;
import com.asset.support.MySqlIntegrationTestSupport;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.vo.asset.AssetImportPreviewVO;
import com.asset.vo.asset.AssetImportResultVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.BeanUtils;
import org.springframework.mock.web.MockMultipartFile;

class ImportAndMapperMySqlIT extends MySqlIntegrationTestSupport {
    @Autowired private AssetImportService importService;
    @Autowired private AssetApplyService applyService;
    @Autowired private AssetMapper assetMapper;
    @Autowired private AssetImportBatchMapper batchMapper;
    @Autowired private AssetImportRowMapper rowMapper;

    @Test
    void should_confirmImport_andPersistDeterministicResult() {
        loginAs(ADMIN_ID, "mysql_it_admin", "集成测试管理员");

        AssetImportResultVO result = importService.confirm(920001L, "mysql-it-import-confirm");

        AssetImportBatch batch = batchMapper.selectById(920001L);
        AssetImportRow row = rowMapper.selectById(920001L);
        Asset imported = assetMapper.selectOne(new LambdaQueryWrapper<Asset>()
            .eq(Asset::getAssetCode, "MYSQL-IT-IMPORTED"));
        assertThat(result.getStatus()).isEqualTo("SUCCEEDED");
        assertThat(result.getImportedRows()).isEqualTo(1);
        assertThat(batch.getIdempotencyKey()).isEqualTo("mysql-it-import-confirm");
        assertThat(row.getStatus()).isEqualTo("IMPORTED");
        assertThat(row.getAssetId()).isEqualTo(imported.getAssetId());
        assertThat(imported.getCategoryId()).isEqualTo(920001L);
        assertThat(imported.getStatus()).isEqualTo(1);
    }

    @Test
    void should_rejectStaleMapperUpdate_withOptimisticLock() {
        Asset current = assetMapper.selectById(920004L);
        Asset stale = new Asset();
        BeanUtils.copyProperties(current, stale);
        current.setRemark("first update");
        stale.setRemark("stale update");

        int firstUpdated = assetMapper.updateById(current);
        int staleUpdated = assetMapper.updateById(stale);

        Asset persisted = assetMapper.selectById(920004L);
        assertThat(firstUpdated).isEqualTo(1);
        assertThat(staleUpdated).isZero();
        assertThat(persisted.getRemark()).isEqualTo("first update");
        assertThat(persisted.getVersion()).isEqualTo(1);
    }

    @Test
    void should_queryApplyByRelatedAssetKeyword_usingMySqlData() {
        AssetApplyQueryDTO query = new AssetApplyQueryDTO();
        query.setKeyword("审批回滚资产 A");
        query.setPage(1);
        query.setPageSize(10);

        List<AssetApplyVO> records = applyService.pageApplies(query).getRecords();

        assertThat(records).extracting(AssetApplyVO::getApplyId).containsExactly(920001L);
        assertThat(records.get(0).getAssetIds()).containsExactly(920007L);
    }

    @Test
    @Timeout(90)
    void should_previewAndConfirmOneThousandDeterministicImportRows() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "mysql-it-bulk-import.xlsx",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bulkImportWorkbook(1000));
        AssetImportPreviewVO preview = importService.preview(file);
        AssetImportBatch batch = batchMapper.selectById(preview.getBatchId());

        try {
            assertThat(preview.getTotalRows()).isEqualTo(1000);
            assertThat(preview.getValidRows()).isEqualTo(1000);
            assertThat(preview.getErrorRows()).isZero();
            assertThat(preview.getRows()).hasSize(100);

            AssetImportResultVO result = importService.confirm(preview.getBatchId(), "mysql-it-bulk-import-confirm");

            assertThat(result.getStatus()).isEqualTo("SUCCEEDED");
            assertThat(result.getImportedRows()).isEqualTo(1000);
            assertThat(assetMapper.selectCount(new LambdaQueryWrapper<Asset>()
                .likeRight(Asset::getAssetCode, "MYSQL-IMPORT-BULK-"))).isEqualTo(1000);
            assertThat(rowMapper.selectCount(new LambdaQueryWrapper<AssetImportRow>()
                .eq(AssetImportRow::getBatchId, preview.getBatchId())
                .eq(AssetImportRow::getStatus, "IMPORTED"))).isEqualTo(1000);
        } finally {
            assetMapper.delete(new LambdaQueryWrapper<Asset>()
                .likeRight(Asset::getAssetCode, "MYSQL-IMPORT-BULK-"));
            rowMapper.delete(new LambdaQueryWrapper<AssetImportRow>()
                .eq(AssetImportRow::getBatchId, preview.getBatchId()));
            batchMapper.deleteById(preview.getBatchId());
            if (batch != null && batch.getStoredFilePath() != null) {
                Files.deleteIfExists(Path.of(batch.getStoredFilePath()));
            }
        }
    }

    private byte[] bulkImportWorkbook(int count) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("assets");
            Row header = sheet.createRow(0);
            String[] headers = {"assetCode", "assetName", "categoryCode", "unitPrice", "usefulLife"};
            for (int column = 0; column < headers.length; column++) {
                header.createCell(column).setCellValue(headers[column]);
            }
            for (int index = 0; index < count; index++) {
                Row row = sheet.createRow(index + 1);
                row.createCell(0).setCellValue("MYSQL-IMPORT-BULK-" + String.format("%04d", index));
                row.createCell(1).setCellValue("批量导入测试资产 " + index);
                row.createCell(2).setCellValue("MYSQL_IT_DEVICE");
                row.createCell(3).setCellValue("1000.00");
                row.createCell(4).setCellValue("36");
            }
            workbook.write(output);
            return output.toByteArray();
        }
    }
}
