package com.asset.controller.asset;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetScrapApproveDTO;
import com.asset.dto.asset.AssetScrapCreateDTO;
import com.asset.dto.asset.AssetScrapDisposeDTO;
import com.asset.dto.asset.AssetScrapQueryDTO;
import com.asset.service.asset.AssetScrapService;
import com.asset.vo.asset.AssetScrapVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/scraps")
public class AssetScrapController {
    private final AssetScrapService assetScrapService;

    @Operation(summary = "分页查询报废")
    @PreAuthorize("hasAuthority('asset:scrap:list')")
    @GetMapping
    public Result<PageResult<AssetScrapVO>> list(AssetScrapQueryDTO query) {
        return Result.ok(assetScrapService.pageScraps(query));
    }

    @Operation(summary = "新增报废")
    @OperationLog(module = "资产报废", operation = "新增报废", target = "asset_scrap")
    @PreAuthorize("hasAuthority('asset:scrap:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody AssetScrapCreateDTO body) {
        assetScrapService.createScrap(body);
        return Result.ok();
    }

    @Operation(summary = "审批报废")
    @OperationLog(module = "资产报废", operation = "审批报废", target = "asset_scrap")
    @PreAuthorize("hasAuthority('asset:scrap:approve')")
    @PutMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id, @Valid @RequestBody AssetScrapApproveDTO body) {
        assetScrapService.approveScrap(id, body);
        return Result.ok();
    }

    @Operation(summary = "登记处置")
    @OperationLog(module = "资产报废", operation = "登记处置", target = "asset_scrap")
    @PreAuthorize("hasAuthority('asset:scrap:dispose')")
    @PutMapping("/{id}/dispose")
    public Result<Void> dispose(@PathVariable Long id, @Valid @RequestBody AssetScrapDisposeDTO body) {
        assetScrapService.disposeScrap(id, body);
        return Result.ok();
    }
}
