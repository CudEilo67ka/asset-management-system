package com.asset.controller.asset;

import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.service.asset.AssetReportService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/reports")
public class AssetReportController {
    private final AssetReportService assetReportService;

    @Operation(summary = "资产总览")
    @PreAuthorize("hasAuthority('asset:report:view')")
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(assetReportService.overview());
    }

    @Operation(summary = "分类统计")
    @PreAuthorize("hasAuthority('asset:report:view')")
    @GetMapping("/category")
    public Result<PageResult<Map<String, Object>>> category() {
        return Result.ok(assetReportService.category());
    }

    @Operation(summary = "部门统计")
    @PreAuthorize("hasAuthority('asset:report:view')")
    @GetMapping("/dept")
    public Result<PageResult<Map<String, Object>>> dept() {
        return Result.ok(assetReportService.dept());
    }

    @Operation(summary = "资产变动报表")
    @PreAuthorize("hasAuthority('asset:report:view')")
    @GetMapping("/changes")
    public Result<PageResult<Map<String, Object>>> changes(@RequestParam String startDate, @RequestParam String endDate) {
        return Result.ok(assetReportService.changes(startDate, endDate));
    }

    @Operation(summary = "折旧报表")
    @PreAuthorize("hasAuthority('asset:report:view')")
    @GetMapping("/depreciation")
    public Result<PageResult<Map<String, Object>>> depreciation() {
        return Result.ok(assetReportService.depreciation());
    }

    @Operation(summary = "维修统计")
    @PreAuthorize("hasAuthority('asset:report:view')")
    @GetMapping("/repair")
    public Result<PageResult<Map<String, Object>>> repair() {
        return Result.ok(assetReportService.repair());
    }
}
