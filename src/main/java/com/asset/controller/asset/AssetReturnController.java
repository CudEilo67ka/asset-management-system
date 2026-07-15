package com.asset.controller.asset;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetReturnConfirmDTO;
import com.asset.dto.asset.AssetReturnQueryDTO;
import com.asset.service.asset.AssetReturnService;
import com.asset.vo.asset.AssetReturnVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/returns")
public class AssetReturnController {
    private final AssetReturnService assetReturnService;

    @Operation(summary = "分页查询归还")
    @PreAuthorize("hasAuthority('asset:return:list')")
    @GetMapping
    public Result<PageResult<AssetReturnVO>> list(AssetReturnQueryDTO query) {
        return Result.ok(assetReturnService.pageReturns(query));
    }

    @Operation(summary = "确认归还")
    @OperationLog(module = "资产归还", operation = "确认归还", target = "asset_return")
    @PreAuthorize("hasAuthority('asset:return:confirm')")
    @PutMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id, @Valid @RequestBody AssetReturnConfirmDTO body) {
        assetReturnService.confirmReturn(id, body);
        return Result.ok();
    }

    @Operation(summary = "驳回归还")
    @OperationLog(module = "资产归还", operation = "驳回归还", target = "asset_return")
    @PreAuthorize("hasAuthority('asset:return:confirm')")
    @PutMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody AssetReturnConfirmDTO body) {
        assetReturnService.rejectReturn(id, body);
        return Result.ok();
    }
}
