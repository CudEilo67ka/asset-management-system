package com.asset.controller.asset;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetRepairAcceptDTO;
import com.asset.dto.asset.AssetRepairCompleteDTO;
import com.asset.dto.asset.AssetRepairQueryDTO;
import com.asset.service.asset.AssetRepairService;
import com.asset.vo.asset.AssetRepairVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/repairs")
public class AssetRepairController {
    private final AssetRepairService assetRepairService;

    @Operation(summary = "分页查询维修")
    @PreAuthorize("hasAuthority('asset:repair:list')")
    @GetMapping
    public Result<PageResult<AssetRepairVO>> list(AssetRepairQueryDTO query) {
        return Result.ok(assetRepairService.pageRepairs(query));
    }

    @Operation(summary = "维修详情")
    @PreAuthorize("hasAuthority('asset:repair:query')")
    @GetMapping("/{id}")
    public Result<AssetRepairVO> detail(@PathVariable Long id) {
        return Result.ok(assetRepairService.getRepairDetail(id));
    }

    @Operation(summary = "受理维修")
    @OperationLog(module = "资产维修", operation = "受理维修", target = "asset_repair")
    @PreAuthorize("hasAuthority('asset:repair:update')")
    @PutMapping("/{id}/accept")
    public Result<Void> accept(@PathVariable Long id, @Valid @RequestBody AssetRepairAcceptDTO body) {
        assetRepairService.acceptRepair(id, body);
        return Result.ok();
    }

    @Operation(summary = "完成维修")
    @OperationLog(module = "资产维修", operation = "完成维修", target = "asset_repair")
    @PreAuthorize("hasAuthority('asset:repair:update')")
    @PutMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id, @Valid @RequestBody AssetRepairCompleteDTO body) {
        assetRepairService.completeRepair(id, body);
        return Result.ok();
    }
}
