package com.asset.controller.admin;

import com.asset.annotation.OperationLog;
import com.asset.common.Result;
import com.asset.dto.sys.SysDeptDTO;
import com.asset.service.sys.SysDeptService;
import com.asset.vo.sys.SysDeptVO;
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
@RequestMapping("/admin/depts")
public class SysDeptController {
    private final SysDeptService sysDeptService;

    @Operation(summary = "查询部门树")
    @PreAuthorize("hasAnyAuthority('admin:dept:list','asset:asset:list','asset:asset:create','asset:asset:update','asset:asset:assign')")
    @GetMapping("/tree")
    public Result<List<SysDeptVO>> tree() {
        return Result.ok(sysDeptService.treeDepts());
    }

    @Operation(summary = "新增部门")
    @OperationLog(module = "部门管理", operation = "新增部门", target = "sys_dept")
    @PreAuthorize("hasAuthority('admin:dept:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody SysDeptDTO body) {
        sysDeptService.createDept(body);
        return Result.ok();
    }

    @Operation(summary = "编辑部门")
    @OperationLog(module = "部门管理", operation = "编辑部门", target = "sys_dept")
    @PreAuthorize("hasAuthority('admin:dept:update')")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SysDeptDTO body) {
        sysDeptService.updateDept(id, body);
        return Result.ok();
    }

    @Operation(summary = "删除部门")
    @OperationLog(module = "部门管理", operation = "删除部门", target = "sys_dept")
    @PreAuthorize("hasAuthority('admin:dept:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysDeptService.deleteDept(id);
        return Result.ok();
    }
}
