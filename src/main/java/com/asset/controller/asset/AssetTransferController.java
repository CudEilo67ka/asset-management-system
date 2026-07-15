package com.asset.controller.asset;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetTransferApproveDTO;
import com.asset.dto.asset.AssetTransferCreateDTO;
import com.asset.dto.asset.AssetTransferQueryDTO;
import com.asset.service.asset.AssetTransferService;
import com.asset.vo.asset.AssetTransferVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/transfers")
public class AssetTransferController {
    private final AssetTransferService assetTransferService;

    @Operation(summary = "分页查询调拨")
    @PreAuthorize("hasAuthority('asset:transfer:list')")
    @GetMapping
    public Result<PageResult<AssetTransferVO>> list(AssetTransferQueryDTO query) {
        return Result.ok(assetTransferService.pageTransfers(query));
    }

    @Operation(summary = "新增调拨")
    @OperationLog(module = "资产调拨", operation = "新增调拨", target = "asset_transfer")
    @PreAuthorize("hasAuthority('asset:transfer:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody AssetTransferCreateDTO body) {
        assetTransferService.createTransfer(body);
        return Result.ok();
    }

    @Operation(summary = "审批调拨")
    @OperationLog(module = "资产调拨", operation = "审批调拨", target = "asset_transfer")
    @PreAuthorize("hasAuthority('asset:transfer:approve')")
    @PutMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id, @Valid @RequestBody AssetTransferApproveDTO body) {
        assetTransferService.approveTransfer(id, body);
        return Result.ok();
    }
}
