package com.asset.controller.admin;

import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.sys.SysLogLoginQueryDTO;
import com.asset.dto.sys.SysLogOperationQueryDTO;
import com.asset.service.sys.SysLogLoginService;
import com.asset.service.sys.SysLogOperationService;
import com.asset.vo.sys.SysLogLoginVO;
import com.asset.vo.sys.SysLogOperationVO;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/logs")
public class SysLogController {
    private final SysLogOperationService sysLogOperationService;
    private final SysLogLoginService sysLogLoginService;

    @Operation(summary = "操作日志")
    @PreAuthorize("hasAuthority('admin:log:list')")
    @GetMapping("/operation")
    public Result<PageResult<SysLogOperationVO>> operation(SysLogOperationQueryDTO query) {
        return Result.ok(sysLogOperationService.pageOperations(query));
    }

    @Operation(summary = "登录日志")
    @PreAuthorize("hasAuthority('admin:log:list')")
    @GetMapping("/login")
    public Result<PageResult<SysLogLoginVO>> login(SysLogLoginQueryDTO query) {
        return Result.ok(sysLogLoginService.pageLogins(query));
    }
}
