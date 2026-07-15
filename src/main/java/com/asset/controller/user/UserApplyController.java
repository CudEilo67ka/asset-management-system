package com.asset.controller.user;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetApplyCreateDTO;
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
@RequestMapping("/user/applies")
public class UserApplyController {
    private final AssetApplyService assetApplyService;

    @Operation(summary = "发起申领")
    @OperationLog(module = "用户申领", operation = "发起申领", target = "asset_apply")
    @PreAuthorize("hasAuthority('user:apply:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody AssetApplyCreateDTO body) {
        assetApplyService.createApply(body);
        return Result.ok();
    }

    @Operation(summary = "查询我的申领")
    @PreAuthorize("hasAuthority('user:apply:view')")
    @GetMapping
    public Result<PageResult<AssetApplyVO>> list(AssetApplyQueryDTO query) {
        return Result.ok(assetApplyService.pageMyApplies(query));
    }

    @Operation(summary = "撤销申领")
    @OperationLog(module = "用户申领", operation = "撤销申领", target = "asset_apply")
    @PreAuthorize("hasAuthority('user:apply:cancel')")
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        assetApplyService.cancelApply(id);
        return Result.ok();
    }
}
