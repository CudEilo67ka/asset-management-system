package com.asset.controller.admin;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.sys.PageQueryDTO;
import com.asset.dto.sys.SysConfigDTO;
import com.asset.service.sys.SysConfigService;
import com.asset.vo.sys.SysConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/configs")
public class SysConfigController {
    private final SysConfigService sysConfigService;

    @Operation(summary = "查询配置")
    @PreAuthorize("hasAuthority('admin:config:list')")
    @GetMapping
    public Result<PageResult<SysConfigVO>> list(PageQueryDTO query) {
        return Result.ok(sysConfigService.pageConfigs(query));
    }

    @Operation(summary = "编辑配置")
    @OperationLog(module = "系统配置", operation = "编辑配置", target = "sys_config")
    @PreAuthorize("hasAuthority('admin:config:update')")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SysConfigDTO body) {
        sysConfigService.updateConfig(id, body);
        return Result.ok();
    }
}
