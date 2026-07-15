package com.asset.controller.asset;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetCheckPlanCreateDTO;
import com.asset.dto.asset.AssetCheckPlanQueryDTO;
import com.asset.dto.asset.AssetCheckResultDTO;
import com.asset.service.asset.AssetCheckPlanService;
import com.asset.vo.asset.AssetCheckPlanVO;
import com.asset.vo.asset.AssetCheckResultVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/check-plans")
public class AssetCheckPlanController {
    private final AssetCheckPlanService assetCheckPlanService;

    @Operation(summary = "分页查询盘点计划")
    @PreAuthorize("hasAuthority('asset:check:list')")
    @GetMapping
    public Result<PageResult<AssetCheckPlanVO>> list(AssetCheckPlanQueryDTO query) {
        return Result.ok(assetCheckPlanService.pagePlans(query));
    }

    @Operation(summary = "新增盘点计划")
    @OperationLog(module = "资产盘点", operation = "新增盘点计划", target = "asset_check_plan")
    @PreAuthorize("hasAuthority('asset:check:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody AssetCheckPlanCreateDTO body) {
        assetCheckPlanService.createPlan(body);
        return Result.ok();
    }

    @Operation(summary = "提交盘点结果")
    @OperationLog(module = "资产盘点", operation = "提交盘点结果", target = "asset_check_result")
    @PreAuthorize("hasAuthority('asset:check:update')")
    @PostMapping("/{planId}/results")
    public Result<Void> submitResults(@PathVariable Long planId, @Valid @RequestBody AssetCheckResultDTO body) {
        assetCheckPlanService.submitResult(planId, body);
        return Result.ok();
    }

    @Operation(summary = "查询盘点结果")
    @PreAuthorize("hasAuthority('asset:check:query')")
    @GetMapping("/{planId}/results")
    public Result<PageResult<AssetCheckResultVO>> results(@PathVariable Long planId,
                                                          @RequestParam(required = false) Integer page,
                                                          @RequestParam(required = false) Integer pageSize) {
        return Result.ok(assetCheckPlanService.listResults(planId, page, pageSize));
    }

    @Operation(summary = "完成盘点")
    @OperationLog(module = "资产盘点", operation = "完成盘点", target = "asset_check_plan")
    @PreAuthorize("hasAuthority('asset:check:complete')")
    @PutMapping("/{planId}/complete")
    public Result<Void> complete(@PathVariable Long planId) {
        assetCheckPlanService.completePlan(planId);
        return Result.ok();
    }
}
