package com.asset.controller.asset;

import com.asset.annotation.OperationLog;
import com.asset.common.Result;
import com.asset.dto.asset.AssetCategoryDTO;
import com.asset.service.asset.AssetCategoryService;
import com.asset.vo.asset.AssetCategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/categories")
public class AssetCategoryController {
    private final AssetCategoryService assetCategoryService;

    @Operation(summary = "查询资产分类树")
    @PreAuthorize("hasAnyAuthority('asset:category:list', 'user:apply:view', 'user:apply:create')")
    @GetMapping("/tree")
    public Result<List<AssetCategoryVO>> tree() {
        return Result.ok(assetCategoryService.treeCategories());
    }

    @Operation(summary = "新增资产分类")
    @OperationLog(module = "资产分类", operation = "新增资产分类", target = "asset_category")
    @PreAuthorize("hasAuthority('asset:category:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody AssetCategoryDTO body) {
        assetCategoryService.createCategory(body);
        return Result.ok();
    }

    @Operation(summary = "编辑资产分类")
    @OperationLog(module = "资产分类", operation = "编辑资产分类", target = "asset_category")
    @PreAuthorize("hasAuthority('asset:category:update')")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AssetCategoryDTO body) {
        assetCategoryService.updateCategory(id, body);
        return Result.ok();
    }

    @Operation(summary = "删除资产分类")
    @OperationLog(module = "资产分类", operation = "删除资产分类", target = "asset_category")
    @PreAuthorize("hasAuthority('asset:category:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        assetCategoryService.deleteCategory(id);
        return Result.ok();
    }
}
