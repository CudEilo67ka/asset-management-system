package com.asset.controller.user;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetReturnQueryDTO;
import com.asset.service.asset.AssetReturnService;
import com.asset.vo.asset.AssetReturnVO;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/user/returns")
public class UserReturnController {
    private final AssetReturnService assetReturnService;

    @Operation(summary = "查询归还记录")
    @PreAuthorize("hasAuthority('user:asset:return')")
    @GetMapping
    public Result<PageResult<AssetReturnVO>> list(AssetReturnQueryDTO query) {
        return Result.ok(assetReturnService.pageMyReturns(query));
    }

    @Operation(summary = "撤销归还")
    @OperationLog(module = "用户归还", operation = "撤销归还", target = "asset_return")
    @PreAuthorize("hasAuthority('user:asset:return')")
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        assetReturnService.cancelReturn(id);
        return Result.ok();
    }
}
