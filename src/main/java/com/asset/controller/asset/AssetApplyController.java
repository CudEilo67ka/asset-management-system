package com.asset.controller.asset;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetApplyApproveDTO;
import com.asset.dto.asset.AssetApplyQueryDTO;
import com.asset.service.asset.AssetApplyService;
import com.asset.vo.asset.AssetApplyVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/asset/applies")
public class AssetApplyController {
    private final AssetApplyService assetApplyService;

    @Operation(summary = "分页查询申领")
    @PreAuthorize("hasAuthority('asset:apply:list')")
    @GetMapping
    public Result<PageResult<AssetApplyVO>> list(AssetApplyQueryDTO query) {
        return Result.ok(assetApplyService.pageApplies(query));
    }

    @Operation(summary = "申领详情")
    @PreAuthorize("hasAuthority('asset:apply:query')")
    @GetMapping("/{id}")
    public Result<AssetApplyVO> detail(@PathVariable Long id) {
        return Result.ok(assetApplyService.getApplyDetail(id));
    }

    @Operation(summary = "审批申领")
    @OperationLog(module = "资产申领", operation = "审批申领", target = "asset_apply")
    @PreAuthorize("hasAuthority('asset:apply:approve')")
    @PutMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id, @Valid @RequestBody AssetApplyApproveDTO body) {
        assetApplyService.approveApply(id, body);
        return Result.ok();
    }
}
