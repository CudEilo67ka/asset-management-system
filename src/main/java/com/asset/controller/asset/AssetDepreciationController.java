package com.asset.controller.asset;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetDepreciationCalculateDTO;
import com.asset.dto.asset.AssetDepreciationQueryDTO;
import com.asset.service.asset.AssetDepreciationService;
import com.asset.vo.asset.AssetDepreciationVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/depreciations")
public class AssetDepreciationController {
    private final AssetDepreciationService assetDepreciationService;

    @Operation(summary = "分页查询折旧")
    @PreAuthorize("hasAuthority('asset:depreciation:list')")
    @GetMapping
    public Result<PageResult<AssetDepreciationVO>> list(AssetDepreciationQueryDTO query) {
        return Result.ok(assetDepreciationService.pageDepreciations(query));
    }

    @Operation(summary = "计算折旧")
    @OperationLog(module = "资产折旧", operation = "计算折旧", target = "asset_depreciation")
    @PreAuthorize("hasAuthority('asset:depreciation:calculate')")
    @PostMapping("/calculate")
    public Result<Void> calculate(@Valid @RequestBody AssetDepreciationCalculateDTO body) {
        assetDepreciationService.calculate(body);
        return Result.ok();
    }
}
