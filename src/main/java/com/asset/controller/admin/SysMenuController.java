package com.asset.controller.admin;

import com.asset.annotation.OperationLog;
import com.asset.common.Result;
import com.asset.dto.sys.SysMenuDTO;
import com.asset.service.sys.SysMenuService;
import com.asset.vo.sys.SysMenuVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/menus")
public class SysMenuController {
    private final SysMenuService sysMenuService;

    @Operation(summary = "查询菜单树")
    @PreAuthorize("hasAuthority('admin:menu:list')")
    @GetMapping("/tree")
    public Result<List<SysMenuVO>> tree() {
        return Result.ok(sysMenuService.treeMenus());
    }

    @Operation(summary = "新增菜单")
    @OperationLog(module = "菜单管理", operation = "新增菜单", target = "sys_menu")
    @PreAuthorize("hasAuthority('admin:menu:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody SysMenuDTO body) {
        sysMenuService.createMenu(body);
        return Result.ok();
    }

    @Operation(summary = "编辑菜单")
    @OperationLog(module = "菜单管理", operation = "编辑菜单", target = "sys_menu")
    @PreAuthorize("hasAuthority('admin:menu:update')")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SysMenuDTO body) {
        sysMenuService.updateMenu(id, body);
        return Result.ok();
    }

    @Operation(summary = "删除菜单")
    @OperationLog(module = "菜单管理", operation = "删除菜单", target = "sys_menu")
    @PreAuthorize("hasAuthority('admin:menu:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysMenuService.deleteMenu(id);
        return Result.ok();
    }
}
