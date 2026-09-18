package com.asset.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.asset.ai.tool.impl.ApplyEvaluationTool;
import com.asset.ai.tool.impl.AssetAssignSimulationTool;
import com.asset.ai.tool.impl.AssetDataQualityTool;
import com.asset.ai.tool.impl.ImportCreatePreviewTool;
import com.asset.common.BusinessException;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetApply;
import com.asset.entity.asset.AssetImportBatch;
import com.asset.entity.asset.AssetImportRow;
import com.asset.entity.asset.AssetRepair;
import com.asset.mapper.asset.AssetApplyMapper;
import com.asset.mapper.asset.AssetImportBatchMapper;
import com.asset.mapper.asset.AssetImportRowMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.mapper.asset.AssetRepairMapper;
import com.asset.support.MySqlIntegrationTestSupport;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;

@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
@Sql(scripts = "/sql/v1_1_mysql_ai_tool_incremental.sql")
@Sql(
    scripts = "/sql/v1_1_mysql_ai_tool_incremental_cleanup.sql",
    executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
)
class AiBusinessToolsMySqlIT extends MySqlIntegrationTestSupport {
    @Autowired
    private AssetDataQualityTool dataQualityTool;
    @Autowired
    private ApplyEvaluationTool applyEvaluationTool;
    @Autowired
    private AssetAssignSimulationTool assignSimulationTool;
    @Autowired
    private ImportCreatePreviewTool importCreatePreviewTool;
    @Autowired
    private AssetMapper assetMapper;
    @Autowired
    private AssetApplyMapper applyMapper;
    @Autowired
    private AssetRepairMapper repairMapper;
    @Autowired
    private AssetImportBatchMapper importBatchMapper;
    @Autowired
    private AssetImportRowMapper importRowMapper;

    @Test
    void should_detectMySqlDataQualityConflicts_withoutChangingBusinessRows() {
        Asset beforeAsset = assetMapper.selectById(930001L);
        AssetRepair beforeRepair = repairMapper.selectById(930001L);

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) dataQualityTool.execute(
            Map.of("keyword", "MYSQL-AI-QUALITY"));

        assertThat(result).containsEntry("snapshotAssetCount", 1)
            .containsEntry("requiresHumanAction", true);
        List<String> issueCodes = ((List<?>) result.get("issues")).stream()
            .map(item -> String.valueOf(((Map<?, ?>) item).get("issueCode")))
            .toList();
        assertThat(issueCodes).contains(
            "TOTAL_PRICE_MISMATCH",
            "PURCHASE_DATE_FUTURE",
            "STATUS_STOCK_WITH_USER",
            "STATUS_NOT_REPAIR_WITH_ORDER");

        Asset afterAsset = assetMapper.selectById(930001L);
        AssetRepair afterRepair = repairMapper.selectById(930001L);
        assertThat(afterAsset.getStatus()).isEqualTo(beforeAsset.getStatus());
        assertThat(afterAsset.getVersion()).isEqualTo(beforeAsset.getVersion());
        assertThat(afterAsset.getDeptId()).isEqualTo(beforeAsset.getDeptId());
        assertThat(afterAsset.getUserId()).isEqualTo(beforeAsset.getUserId());
        assertThat(afterRepair.getStatus()).isEqualTo(beforeRepair.getStatus());
    }

    @Test
    void should_evaluateApprovalFromMySqlSnapshot_withoutChangingApplyOrAssets() {
        AssetApply beforeApply = applyMapper.selectById(920001L);
        long inStockBefore = assetMapper.selectCount(new LambdaQueryWrapper<Asset>()
            .eq(Asset::getCategoryId, 920001L)
            .eq(Asset::getStatus, 1));

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) applyEvaluationTool.execute(Map.of("applyId", 920001L));

        assertThat(result).containsEntry("applyId", 920001L)
            .containsEntry("applyVersion", 0)
            .containsEntry("evaluation", "DRAFT_READY")
            .containsEntry("canPrepareDraft", true);
        assertThat(((Number) result.get("inventoryTotal")).longValue()).isEqualTo(inStockBefore);
        assertThat((List<?>) result.get("recommendedAssetIds")).hasSize(2);

        AssetApply afterApply = applyMapper.selectById(920001L);
        assertThat(afterApply.getStatus()).isEqualTo(beforeApply.getStatus());
        assertThat(afterApply.getVersion()).isEqualTo(beforeApply.getVersion());
        assertThat(assetMapper.selectCount(new LambdaQueryWrapper<Asset>()
            .eq(Asset::getCategoryId, 920001L)
            .eq(Asset::getStatus, 1))).isEqualTo(inStockBefore);
    }

    @Test
    void should_rejectStaleAssignmentSnapshot_withoutChangingMySqlState() {
        AssetApply beforeApply = applyMapper.selectById(920001L);
        Asset beforeFirst = assetMapper.selectById(920007L);
        Asset beforeSecond = assetMapper.selectById(920008L);

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) assignSimulationTool.execute(Map.of(
            "applyId", 920001L,
            "applyVersion", 0,
            "assetIds", List.of(920007L, 920008L),
            "assetVersions", Map.of("920007", 0, "920008", 0)
        ));
        assertThat(result).containsEntry("eligible", true)
            .containsEntry("simulatedApplyStatus", 2)
            .containsEntry("simulatedAssetStatus", 2);

        assertThatThrownBy(() -> assignSimulationTool.execute(Map.of(
            "applyId", 920001L,
            "applyVersion", 99,
            "assetIds", List.of(920007L, 920008L),
            "assetVersions", Map.of("920007", 0, "920008", 0)
        )))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("版本已变化");

        AssetApply afterApply = applyMapper.selectById(920001L);
        Asset afterFirst = assetMapper.selectById(920007L);
        Asset afterSecond = assetMapper.selectById(920008L);
        assertThat(afterApply.getStatus()).isEqualTo(beforeApply.getStatus());
        assertThat(afterApply.getVersion()).isEqualTo(beforeApply.getVersion());
        assertThat(afterFirst.getStatus()).isEqualTo(beforeFirst.getStatus());
        assertThat(afterFirst.getVersion()).isEqualTo(beforeFirst.getVersion());
        assertThat(afterSecond.getStatus()).isEqualTo(beforeSecond.getStatus());
        assertThat(afterSecond.getVersion()).isEqualTo(beforeSecond.getVersion());
    }

    @Test
    void should_persistImportPreviewDraft_withoutWritingAssetMasterData() throws Exception {
        String assetCode = "MYSQL-AI-PREVIEW-001";
        assertThat(assetMapper.selectCount(new LambdaQueryWrapper<Asset>()
            .eq(Asset::getAssetCode, assetCode))).isZero();

        Path storedFile = null;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> result = (Map<String, Object>) importCreatePreviewTool.execute(Map.of(
                "fileName", "mysql-ai-preview.xlsx",
                "headers", List.of("资产编码", "资产名称", "资产分类"),
                "rows", List.of(Map.of(
                    "资产编码", assetCode,
                    "资产名称", "AI 导入预览资产",
                    "资产分类", "MYSQL_IT_DEVICE"
                )),
                "columnMapping", Map.of(
                    "资产编码", "assetCode",
                    "资产名称", "assetName",
                    "资产分类", "categoryCode"
                )
            ));

            Long batchId = ((Number) result.get("batchId")).longValue();
            AssetImportBatch batch = importBatchMapper.selectById(batchId);
            List<AssetImportRow> rows = importRowMapper.selectList(new LambdaQueryWrapper<AssetImportRow>()
                .eq(AssetImportRow::getBatchId, batchId));

            assertThat(result).containsEntry("status", "PREVIEW_READY")
                .containsEntry("validRows", 1)
                .containsEntry("errorRows", 0)
                .containsEntry("requiresHumanAction", true);
            assertThat(batch.getUserId()).isEqualTo(ADMIN_ID);
            assertThat(batch.getStatus()).isEqualTo("PREVIEW_READY");
            assertThat(rows).singleElement().satisfies(row -> {
                assertThat(row.getStatus()).isEqualTo("VALID");
                assertThat(row.getAssetId()).isNull();
                assertThat(row.getNormalizedData()).contains(assetCode, "MYSQL_IT_DEVICE");
            });
            assertThat(assetMapper.selectCount(new LambdaQueryWrapper<Asset>()
                .eq(Asset::getAssetCode, assetCode))).isZero();
            storedFile = Path.of(batch.getStoredFilePath());
        } finally {
            if (storedFile != null) Files.deleteIfExists(storedFile);
        }
    }
}