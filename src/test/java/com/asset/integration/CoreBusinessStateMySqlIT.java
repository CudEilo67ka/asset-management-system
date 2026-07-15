package com.asset.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.asset.common.BusinessException;
import com.asset.dto.asset.AssetApplyApproveDTO;
import com.asset.dto.asset.AssetCheckResultDTO;
import com.asset.dto.asset.AssetDepreciationCalculateDTO;
import com.asset.dto.asset.AssetRepairCompleteDTO;
import com.asset.dto.asset.AssetReturnConfirmDTO;
import com.asset.dto.asset.AssetScrapApproveDTO;
import com.asset.dto.asset.AssetScrapDisposeDTO;
import com.asset.dto.asset.AssetTransferApproveDTO;
import com.asset.entity.asset.Asset;
import com.asset.entity.asset.AssetApply;
import com.asset.entity.asset.AssetCheckPlan;
import com.asset.entity.asset.AssetDepreciation;
import com.asset.entity.asset.AssetRepair;
import com.asset.entity.asset.AssetReturn;
import com.asset.entity.asset.AssetScrap;
import com.asset.entity.asset.AssetTransfer;
import com.asset.mapper.asset.AssetApplyMapper;
import com.asset.mapper.asset.AssetCheckPlanMapper;
import com.asset.mapper.asset.AssetDepreciationMapper;
import com.asset.mapper.asset.AssetMapper;
import com.asset.mapper.asset.AssetRepairMapper;
import com.asset.mapper.asset.AssetReturnMapper;
import com.asset.mapper.asset.AssetScrapMapper;
import com.asset.mapper.asset.AssetTransferMapper;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetCheckPlanService;
import com.asset.service.asset.AssetDepreciationService;
import com.asset.service.asset.AssetRepairService;
import com.asset.service.asset.AssetReturnService;
import com.asset.service.asset.AssetScrapService;
import com.asset.service.asset.AssetTransferService;
import com.asset.support.MySqlIntegrationTestSupport;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;

class CoreBusinessStateMySqlIT extends MySqlIntegrationTestSupport {
    @Autowired private AssetMapper assetMapper;
    @Autowired private AssetApplyMapper applyMapper;
    @Autowired private AssetReturnMapper returnMapper;
    @Autowired private AssetTransferMapper transferMapper;
    @Autowired private AssetRepairMapper repairMapper;
    @Autowired private AssetCheckPlanMapper checkPlanMapper;
    @Autowired private AssetDepreciationMapper depreciationMapper;
    @Autowired private AssetScrapMapper scrapMapper;
    @Autowired private AssetApplyService applyService;
    @Autowired private AssetReturnService returnService;
    @Autowired private AssetTransferService transferService;
    @Autowired private AssetRepairService repairService;
    @Autowired private AssetCheckPlanService checkPlanService;
    @Autowired private AssetDepreciationService depreciationService;
    @Autowired private AssetScrapService scrapService;

    @Test
    void should_confirmReturn_andPersistAssetFinalState() {
        AssetReturnConfirmDTO dto = new AssetReturnConfirmDTO();
        dto.setConfirmComment("MySQL 集成确认");

        returnService.confirmReturn(920001L, dto);

        AssetReturn assetReturn = returnMapper.selectById(920001L);
        Asset asset = assetMapper.selectById(920001L);
        assertThat(assetReturn.getStatus()).isEqualTo(2);
        assertThat(assetReturn.getConfirmUserId()).isEqualTo(ADMIN_ID);
        assertThat(asset.getStatus()).isEqualTo(1);
        assertThat(asset.getUserId()).isNull();
        assertThatThrownBy(() -> returnService.confirmReturn(920001L, dto))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅待确认归还可确认");
    }

    @Test
    void should_rejectReturn_andKeepOriginalHolder() {
        AssetReturnConfirmDTO dto = new AssetReturnConfirmDTO();
        dto.setConfirmComment("归还驳回");

        returnService.rejectReturn(920001L, dto);

        AssetReturn assetReturn = returnMapper.selectById(920001L);
        Asset asset = assetMapper.selectById(920001L);
        assertThat(assetReturn.getStatus()).isEqualTo(3);
        assertThat(asset.getStatus()).isEqualTo(2);
        assertThat(asset.getUserId()).isEqualTo(REQUESTER_ID);
        assertThatThrownBy(() -> returnService.rejectReturn(920001L, dto))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅待确认归还可驳回");
    }

    @Test
    void should_cancelReturnOnlyOnce_whenRequesterOwnsReturn() {
        loginAs(REQUESTER_ID, "mysql_it_user", "集成测试用户");

        returnService.cancelReturn(920001L);

        AssetReturn assetReturn = returnMapper.selectById(920001L);
        Asset asset = assetMapper.selectById(920001L);
        assertThat(assetReturn.getStatus()).isEqualTo(4);
        assertThat(asset.getStatus()).isEqualTo(2);
        assertThat(asset.getUserId()).isEqualTo(REQUESTER_ID);
        assertThatThrownBy(() -> returnService.cancelReturn(920001L))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅待确认归还可撤销");
    }

    @Test
    void should_executeTransfer_whenApprovalPasses() {
        AssetTransferApproveDTO dto = new AssetTransferApproveDTO();
        dto.setStatus(2);
        dto.setApproveComment("同意调拨");

        transferService.approveTransfer(920001L, dto);

        AssetTransfer transfer = transferMapper.selectById(920001L);
        Asset asset = assetMapper.selectById(920002L);
        assertThat(transfer.getStatus()).isEqualTo(4);
        assertThat(transfer.getExecuteTime()).isNotNull();
        assertThat(asset.getDeptId()).isEqualTo(920002L);
        assertThat(asset.getUserId()).isEqualTo(920002L);
        assertThat(asset.getStatus()).isEqualTo(2);
        assertThatThrownBy(() -> transferService.approveTransfer(920001L, dto))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅待审批调拨可审批");
    }

    @Test
    void should_rejectTransfer_withoutChangingAsset() {
        AssetTransferApproveDTO dto = new AssetTransferApproveDTO();
        dto.setStatus(3);
        dto.setApproveComment("驳回调拨");

        transferService.approveTransfer(920001L, dto);

        AssetTransfer transfer = transferMapper.selectById(920001L);
        Asset asset = assetMapper.selectById(920002L);
        assertThat(transfer.getStatus()).isEqualTo(3);
        assertThat(transfer.getExecuteTime()).isNull();
        assertThat(asset.getDeptId()).isEqualTo(920001L);
        assertThat(asset.getUserId()).isEqualTo(920001L);
        assertThat(asset.getStatus()).isEqualTo(2);
    }

    @Test
    void should_rollbackRepairCompletion_whenAssetStateChanged() {
        Asset changed = assetMapper.selectById(920003L);
        changed.setStatus(2);
        assetMapper.updateById(changed);
        AssetRepairCompleteDTO dto = new AssetRepairCompleteDTO();
        dto.setRepairUser("集成测试维修单位");
        dto.setRepairDesc("维修完成但资产状态冲突");
        dto.setRepairCost(new BigDecimal("100.00"));

        assertThatThrownBy(() -> repairService.completeRepair(920001L, dto))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅维修中资产");

        AssetRepair repair = repairMapper.selectById(920001L);
        assertThat(repair.getStatus()).isEqualTo(2);
        assertThat(repair.getCompleteTime()).isNull();
    }

    @Test
    void should_completeRepairOnlyOnce_andRestoreAssetState() {
        AssetRepairCompleteDTO dto = new AssetRepairCompleteDTO();
        dto.setRepairUser("集成测试维修单位");
        dto.setRepairDesc("正常完成维修");
        dto.setRepairCost(new BigDecimal("120.00"));

        repairService.completeRepair(920001L, dto);

        AssetRepair repair = repairMapper.selectById(920001L);
        Asset asset = assetMapper.selectById(920003L);
        assertThat(repair.getStatus()).isEqualTo(3);
        assertThat(asset.getStatus()).isEqualTo(2);
        assertThatThrownBy(() -> repairService.completeRepair(920001L, dto))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅维修中工单可完成");
    }

    @Test
    void should_refreshCounts_andCompleteCheckPlan() {
        AssetCheckResultDTO dto = new AssetCheckResultDTO();
        dto.setAssetId(920004L);
        dto.setCheckStatus(3);
        dto.setRemark("盘亏测试");

        checkPlanService.submitResult(920001L, dto);
        checkPlanService.completePlan(920001L);

        AssetCheckPlan plan = checkPlanMapper.selectById(920001L);
        assertThat(plan.getStatus()).isEqualTo(2);
        assertThat(plan.getCheckedCount()).isEqualTo(1);
        assertThat(plan.getLossCount()).isEqualTo(1);
        assertThatThrownBy(() -> checkPlanService.completePlan(920001L))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅进行中计划可完成");
    }

    @Test
    void should_calculateDepreciation_andUpdateAssetAccumulatedValue() {
        AssetDepreciationCalculateDTO dto = new AssetDepreciationCalculateDTO();
        dto.setPeriod("2099-01");

        depreciationService.calculate(dto);

        AssetDepreciation record = depreciationMapper.selectOne(new LambdaQueryWrapper<AssetDepreciation>()
            .eq(AssetDepreciation::getAssetId, 920005L)
            .eq(AssetDepreciation::getPeriod, "2099-01"));
        Asset asset = assetMapper.selectById(920005L);
        assertThat(record).isNotNull();
        assertThat(record.getDepreciationAmount()).isEqualByComparingTo("950.00");
        assertThat(record.getNetValue()).isEqualByComparingTo("11050.00");
        assertThat(asset.getAccumulatedDepreciation()).isEqualByComparingTo("950.00");
    }

    @Test
    void should_onlyScrapAsset_afterApprovedDisposal() {
        AssetScrapApproveDTO approve = new AssetScrapApproveDTO();
        approve.setStatus(2);
        approve.setApproveComment("批准报废");
        scrapService.approveScrap(920001L, approve);
        assertThat(assetMapper.selectById(920006L).getStatus()).isEqualTo(2);

        AssetScrapDisposeDTO dispose = new AssetScrapDisposeDTO();
        dispose.setDisposalMethod(3);
        dispose.setDisposalDesc("测试销毁");
        scrapService.disposeScrap(920001L, dispose);

        AssetScrap scrap = scrapMapper.selectById(920001L);
        Asset asset = assetMapper.selectById(920006L);
        assertThat(scrap.getStatus()).isEqualTo(4);
        assertThat(asset.getStatus()).isEqualTo(4);
        assertThat(asset.getUserId()).isNull();
        assertThatThrownBy(() -> scrapService.disposeScrap(920001L, dispose))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅已通过报废单可处置");
    }

    @Test
    void should_rejectAndPreventRepeatedApplyApproval() {
        AssetApplyApproveDTO dto = new AssetApplyApproveDTO();
        dto.setStatus(3);
        dto.setApproveComment("驳回申领");

        applyService.approveApply(920001L, dto);

        AssetApply apply = applyMapper.selectById(920001L);
        assertThat(apply.getStatus()).isEqualTo(3);
        assertThat(assetMapper.selectById(920007L).getStatus()).isEqualTo(1);
        assertThat(assetMapper.selectById(920008L).getStatus()).isEqualTo(1);
        assertThatThrownBy(() -> applyService.approveApply(920001L, dto))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅待审批申领可审批");
    }

    @Test
    void should_cancelApplyOnlyOnce_whenRequesterOwnsApply() {
        loginAs(REQUESTER_ID, "mysql_it_user", "集成测试用户");

        applyService.cancelApply(920001L);

        assertThat(applyMapper.selectById(920001L).getStatus()).isEqualTo(4);
        assertThatThrownBy(() -> applyService.cancelApply(920001L))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("仅待审批申领可撤销");
    }

    @Test
    void should_rollbackMultiAssetApproval_whenDetailInsertConflicts() {
        AssetApplyApproveDTO dto = new AssetApplyApproveDTO();
        dto.setStatus(2);
        dto.setAssetIds(List.of(920007L, 920008L));
        dto.setApproveComment("触发明细唯一键冲突");

        assertThatThrownBy(() -> applyService.approveApply(920001L, dto))
            .isInstanceOf(DuplicateKeyException.class);

        AssetApply apply = applyMapper.selectById(920001L);
        assertThat(apply.getStatus()).isEqualTo(1);
        assertThat(assetMapper.selectById(920007L).getStatus()).isEqualTo(1);
        assertThat(assetMapper.selectById(920008L).getStatus()).isEqualTo(1);
    }
}
