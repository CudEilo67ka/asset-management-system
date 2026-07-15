package com.asset.service.asset;

import com.asset.common.PageResult;
import com.asset.dto.asset.AssetCheckPlanCreateDTO;
import com.asset.dto.asset.AssetCheckPlanQueryDTO;
import com.asset.dto.asset.AssetCheckResultDTO;
import com.asset.entity.asset.AssetCheckPlan;
import com.asset.vo.asset.AssetCheckPlanVO;
import com.asset.vo.asset.AssetCheckResultVO;
import com.baomidou.mybatisplus.extension.service.IService;

public interface AssetCheckPlanService extends IService<AssetCheckPlan> {
    PageResult<AssetCheckPlanVO> pagePlans(AssetCheckPlanQueryDTO query);

    void createPlan(AssetCheckPlanCreateDTO dto);

    void submitResult(Long planId, AssetCheckResultDTO dto);

    PageResult<AssetCheckResultVO> listResults(Long planId, Integer page, Integer pageSize);

    void completePlan(Long planId);
}
