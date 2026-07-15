package com.asset.controller.user;

import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetQueryDTO;
import com.asset.dto.asset.AssetReturnCreateDTO;
import com.asset.service.asset.AssetReturnService;
import com.asset.service.asset.AssetService;
import com.asset.vo.asset.AssetVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/user/assets")
public class UserAssetController {
    private final AssetService assetService;
    private final AssetReturnService assetReturnService;

    @Operation(summary = "我的资产")
    @PreAuthorize("hasAuthority('user:asset:view')")
    @GetMapping
    public Result<PageResult<AssetVO>> list(AssetQueryDTO query) {
        return Result.ok(assetService.pageMyAssets(query));
    }

    @Operation(summary = "我的资产详情")
    @PreAuthorize("hasAuthority('user:asset:view')")
    @GetMapping("/{id}")
    public Result<AssetVO> detail(@PathVariable Long id) {
        return Result.ok(assetService.getMyAssetDetail(id));
    }

    @Operation(summary = "发起归还")
    @PreAuthorize("hasAuthority('user:asset:return')")
    @PostMapping("/{id}/return")
    public Result<Void> returnAsset(@PathVariable Long id, @Valid @RequestBody AssetReturnCreateDTO body) {
        assetReturnService.createReturn(id, body);
        return Result.ok();
    }
}
