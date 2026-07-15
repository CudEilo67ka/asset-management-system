package com.asset.controller.user;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.AssetRepairCreateDTO;
import com.asset.dto.asset.AssetRepairQueryDTO;
import com.asset.service.asset.AssetRepairService;
import com.asset.util.FileStorageUtils;
import com.asset.vo.asset.AssetRepairVO;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/user/repairs")
public class UserRepairController {
    private final AssetRepairService assetRepairService;
    private final FileStorageUtils fileStorageUtils;

    @Operation(summary = "提交报修")
    @OperationLog(module = "用户报修", operation = "提交报修", target = "asset_repair")
    @PreAuthorize("hasAuthority('user:repair:create')")
    @PostMapping
    public Result<Void> create(@RequestParam Long assetId, @RequestParam String faultDesc, @RequestPart(required = false) MultipartFile[] images) {
        AssetRepairCreateDTO dto = new AssetRepairCreateDTO();
        dto.setAssetId(assetId);
        dto.setFaultDesc(faultDesc);
        dto.setFaultImages(fileStorageUtils.saveRepairImages(images));
        assetRepairService.createRepair(dto);
        return Result.ok();
    }

    @Operation(summary = "查询我的报修")
    @PreAuthorize("hasAuthority('user:repair:view')")
    @GetMapping
    public Result<PageResult<AssetRepairVO>> list(AssetRepairQueryDTO query) {
        return Result.ok(assetRepairService.pageMyRepairs(query));
    }
}
