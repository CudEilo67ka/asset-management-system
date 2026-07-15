package com.asset.controller.asset;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetAssignDTO;
import com.asset.dto.asset.AssetCreateDTO;
import com.asset.dto.asset.AssetQueryDTO;
import com.asset.dto.asset.AssetUpdateDTO;
import com.asset.service.asset.AssetService;
import com.asset.service.asset.AssetImportService;
import com.asset.util.AssetExcelUtils;
import com.asset.vo.asset.AssetImportPreviewVO;
import com.asset.vo.asset.AssetImportResultVO;
import com.asset.vo.asset.AssetVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/assets")
public class AssetController {
    private final AssetService assetService;
    private final AssetImportService assetImportService;

    @Operation(summary = "分页查询")
    @PreAuthorize("hasAuthority('asset:asset:list')")
    @GetMapping
    public Result<PageResult<AssetVO>> list(AssetQueryDTO query) {
        return Result.ok(assetService.pageAssets(query));
    }

    @Operation(summary = "查询详情")
    @PreAuthorize("hasAuthority('asset:asset:query')")
    @GetMapping("/{id}")
    public Result<AssetVO> detail(@PathVariable Long id) {
        return Result.ok(assetService.getAssetDetail(id));
    }

    @Operation(summary = "新增")
    @OperationLog(module = "资产台账", operation = "新增资产", target = "asset")
    @PreAuthorize("hasAuthority('asset:asset:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody AssetCreateDTO body) {
        assetService.createAsset(body);
        return Result.ok();
    }

    @Operation(summary = "编辑")
    @OperationLog(module = "资产台账", operation = "编辑资产", target = "asset")
    @PreAuthorize("hasAuthority('asset:asset:update')")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AssetUpdateDTO body) {
        assetService.updateAsset(id, body);
        return Result.ok();
    }

    @Operation(summary = "删除")
    @OperationLog(module = "资产台账", operation = "删除资产", target = "asset")
    @PreAuthorize("hasAuthority('asset:asset:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        assetService.deleteAsset(id);
        return Result.ok();
    }

    @Operation(summary = "资产导出")
    @PreAuthorize("hasAuthority('asset:asset:export')")
    @GetMapping("/export")
    public void export(AssetQueryDTO query, HttpServletResponse response) {
        AssetExcelUtils.writeAssets(assetService.listAssetsForExport(query), response);
    }

    @Operation(summary = "资产导入")
    @PreAuthorize("hasAuthority('asset:asset:import')")
    @PostMapping("/import")
    public Result<AssetImportPreviewVO> importAssets(@RequestPart("file") MultipartFile file) {
        return Result.ok(assetImportService.preview(file));
    }

    @Operation(summary = "资产导入预览")
    @PreAuthorize("hasAuthority('asset:asset:import')")
    @PostMapping("/import/preview")
    public Result<AssetImportPreviewVO> previewImport(@RequestPart("file") MultipartFile file) {
        return Result.ok(assetImportService.preview(file));
    }

    @Operation(summary = "确认资产导入")
    @OperationLog(module = "资产台账", operation = "确认资产导入", target = "asset_import_batch")
    @PreAuthorize("hasAuthority('asset:asset:import')")
    @PostMapping("/import/{batchId}/confirm")
    public Result<AssetImportResultVO> confirmImport(@PathVariable Long batchId,
                                                     @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return Result.ok(assetImportService.confirm(batchId, idempotencyKey));
    }

    @Operation(summary = "查询资产导入结果")
    @PreAuthorize("hasAuthority('asset:asset:import')")
    @GetMapping("/import/{batchId}/result")
    public Result<AssetImportResultVO> importResult(@PathVariable Long batchId) {
        return Result.ok(assetImportService.result(batchId));
    }

    @Operation(summary = "下载资产导入错误报告")
    @PreAuthorize("hasAuthority('asset:asset:import')")
    @GetMapping("/import/{batchId}/errors")
    public void importErrors(@PathVariable Long batchId, HttpServletResponse response) {
        assetImportService.writeErrors(batchId, response);
    }

    @Operation(summary = "下载导入模板")
    @PreAuthorize("hasAuthority('asset:asset:import')")
    @GetMapping("/import/template")
    public void template(HttpServletResponse response) {
        assetImportService.writeTemplate(response);
    }

    @Operation(summary = "分配资产")
    @OperationLog(module = "资产台账", operation = "分配资产", target = "asset")
    @PreAuthorize("hasAuthority('asset:asset:assign')")
    @PutMapping("/{id}/assign")
    public Result<Void> assign(@PathVariable Long id, @Valid @RequestBody AssetAssignDTO body) {
        assetService.assignAsset(id, body);
        return Result.ok();
    }

    @Operation(summary = "回收资产")
    @OperationLog(module = "资产台账", operation = "回收资产", target = "asset")
    @PreAuthorize("hasAuthority('asset:asset:reclaim')")
    @PutMapping("/{id}/reclaim")
    public Result<Void> reclaim(@PathVariable Long id) {
        assetService.reclaimAsset(id);
        return Result.ok();
    }
}
