package com.asset.controller.admin;

import com.asset.annotation.OperationLog;
import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.sys.PageQueryDTO;
import com.asset.dto.sys.SysRoleDTO;
import com.asset.service.sys.SysRoleService;
import com.asset.vo.sys.SysRoleVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/roles")
public class SysRoleController {
    private final SysRoleService sysRoleService;

    @Operation(summary = "分页查询")
    @PreAuthorize("hasAuthority('admin:role:list')")
    @GetMapping
    public Result<PageResult<SysRoleVO>> list(PageQueryDTO query) {
        return Result.ok(sysRoleService.pageRoles(query));
    }

    @Operation(summary = "查询详情")
    @PreAuthorize("hasAuthority('admin:role:query')")
    @GetMapping("/{id}")
    public Result<SysRoleVO> detail(@PathVariable Long id) {
        return Result.ok(sysRoleService.getRoleDetail(id));
    }

    @Operation(summary = "新增")
    @OperationLog(module = "角色管理", operation = "新增角色", target = "sys_role")
    @PreAuthorize("hasAuthority('admin:role:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody SysRoleDTO body) {
        sysRoleService.createRole(body);
        return Result.ok();
    }

    @Operation(summary = "编辑")
    @OperationLog(module = "角色管理", operation = "编辑角色", target = "sys_role")
    @PreAuthorize("hasAuthority('admin:role:update')")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SysRoleDTO body) {
        sysRoleService.updateRole(id, body);
        return Result.ok();
    }

    @Operation(summary = "删除")
    @OperationLog(module = "角色管理", operation = "删除角色", target = "sys_role")
    @PreAuthorize("hasAuthority('admin:role:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysRoleService.deleteRole(id);
        return Result.ok();
    }
}
