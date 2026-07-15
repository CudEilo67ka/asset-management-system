package com.asset.controller.admin;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.sys.SysUserCreateDTO;
import com.asset.dto.sys.SysUserQueryDTO;
import com.asset.dto.sys.SysUserStatusDTO;
import com.asset.dto.sys.SysUserUpdateDTO;
import com.asset.service.sys.SysUserService;
import com.asset.vo.sys.SysUserVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/users")
public class SysUserController {
    private final SysUserService sysUserService;

    @Operation(summary = "分页查询")
    @PreAuthorize("hasAnyAuthority('admin:user:list','asset:asset:list','asset:asset:create','asset:asset:update','asset:asset:assign')")
    @GetMapping
    public Result<PageResult<SysUserVO>> list(SysUserQueryDTO query) {
        return Result.ok(sysUserService.pageUsers(query));
    }

    @Operation(summary = "查询详情")
    @PreAuthorize("hasAuthority('admin:user:query')")
    @GetMapping("/{id}")
    public Result<SysUserVO> detail(@PathVariable Long id) {
        return Result.ok(sysUserService.getUserDetail(id));
    }

    @Operation(summary = "新增")
    @OperationLog(module = "用户管理", operation = "新增用户", target = "sys_user")
    @PreAuthorize("hasAuthority('admin:user:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody SysUserCreateDTO body) {
        sysUserService.createUser(body);
        return Result.ok();
    }

    @Operation(summary = "编辑")
    @OperationLog(module = "用户管理", operation = "编辑用户", target = "sys_user")
    @PreAuthorize("hasAuthority('admin:user:update')")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SysUserUpdateDTO body) {
        sysUserService.updateUser(id, body);
        return Result.ok();
    }

    @Operation(summary = "删除")
    @OperationLog(module = "用户管理", operation = "删除用户", target = "sys_user")
    @PreAuthorize("hasAuthority('admin:user:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysUserService.disableUser(id);
        return Result.ok();
    }

    @Operation(summary = "重置密码")
    @OperationLog(module = "用户管理", operation = "重置密码", target = "sys_user")
    @PreAuthorize("hasAuthority('admin:user:reset-password')")
    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        sysUserService.resetPassword(id);
        return Result.ok();
    }

    @Operation(summary = "修改状态")
    @OperationLog(module = "用户管理", operation = "修改用户状态", target = "sys_user")
    @PreAuthorize("hasAuthority('admin:user:update')")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody SysUserStatusDTO body) {
        sysUserService.updateStatus(id, body);
        return Result.ok();
    }
}
