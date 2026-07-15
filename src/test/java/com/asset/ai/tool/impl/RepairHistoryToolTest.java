package com.asset.ai.tool.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.asset.ai.security.AiDataSanitizer;
import com.asset.ai.tool.AiEvidence;
import com.asset.service.asset.AssetRepairService;
import com.asset.service.asset.AssetService;
import com.asset.entity.asset.AssetRepair;
import com.asset.vo.asset.AssetVO;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RepairHistoryToolTest {
    private final AssetService assetService = mock(AssetService.class);
    private final AssetRepairService repairService = mock(AssetRepairService.class);
    private final RepairHistoryTool tool = new RepairHistoryTool(assetService, repairService, new AiDataSanitizer());

    @Test
    void should_returnSanitizedRepairHistoryWithoutIdentityOrImageFields() {
        AssetVO asset = new AssetVO();
        asset.setAssetId(30L);
        asset.setVersion(4);
        AssetRepair repair = new AssetRepair();
        repair.setRepairId(50L);
        repair.setRepairNo("RP-50");
        repair.setStatus(3);
        repair.setFaultDesc("联系电话 13812345678，token=raw-secret");
        repair.setFaultImages("/uploads/private.png");
        repair.setUserId(7L);
        repair.setRepairUser("外部维修人员");
        repair.setRepairDesc("已更换部件");
        repair.setRepairCost(new BigDecimal("120.50"));
        repair.setCreateTime(LocalDateTime.of(2026, 7, 1, 10, 0));
        when(assetService.getAssetDetail(30L)).thenReturn(asset);
        when(repairService.listRepairHistoryByAssetIds(List.of(30L))).thenReturn(List.of(repair));

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) tool.execute(Map.of("assetId", 30L));

        assertThat(result).containsEntry("assetId", 30L)
            .containsEntry("assetVersion", 4)
            .containsEntry("total", 1)
            .containsEntry("truncated", false);
        @SuppressWarnings("unchecked")
        Map<String, Object> record = (Map<String, Object>) ((List<?>) result.get("records")).get(0);
        assertThat(record).doesNotContainKeys("faultImages", "userId", "userName", "repairUser");
        assertThat(record.get("faultDescription").toString()).contains("***PHONE***").contains("token=***");
        assertThat(result.get("evidence")).asList().allMatch(item -> item instanceof AiEvidence);
    }

    @Test
    void should_flagRepeatedOrOpenRepairsForHumanReview() {
        AssetVO asset = new AssetVO();
        asset.setAssetId(30L);
        asset.setVersion(4);
        AssetRepair first = new AssetRepair();
        first.setRepairId(50L);
        first.setStatus(2);
        AssetRepair second = new AssetRepair();
        second.setRepairId(51L);
        second.setStatus(3);
        when(assetService.getAssetDetail(30L)).thenReturn(asset);
        when(repairService.listRepairHistoryByAssetIds(List.of(30L))).thenReturn(List.of(first, second));

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) tool.execute(Map.of("assetId", 30L));

        assertThat(result).containsEntry("requiresHumanAction", true);
        assertThat(result.get("risks")).asList().hasSize(2);
    }
}