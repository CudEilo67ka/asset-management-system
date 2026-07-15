package com.asset.controller.admin;

import com.asset.annotation.OperationLog;
import com.asset.common.Result;
import com.asset.dto.sys.SysDictDTO;
import com.asset.service.sys.SysDictService;
import com.asset.vo.sys.SysDictVO;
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
@RequestMapping("/admin/dicts")
public class SysDictController {
    private final SysDictService sysDictService;

    @Operation(summary = "查询字典")
    @PreAuthorize("hasAuthority('admin:dict:list')")
    @GetMapping("/{type}")
    public Result<List<SysDictVO>> listByType(@PathVariable String type) {
        return Result.ok(sysDictService.listByType(type));
    }

    @Operation(summary = "新增字典")
    @OperationLog(module = "字典管理", operation = "新增字典", target = "sys_dict")
    @PreAuthorize("hasAuthority('admin:dict:create')")
    @PostMapping
    public Result<Void> create(@Valid @RequestBody SysDictDTO body) {
        sysDictService.createDict(body);
        return Result.ok();
    }

    @Operation(summary = "编辑字典")
    @OperationLog(module = "字典管理", operation = "编辑字典", target = "sys_dict")
    @PreAuthorize("hasAuthority('admin:dict:update')")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SysDictDTO body) {
        sysDictService.updateDict(id, body);
        return Result.ok();
    }

    @Operation(summary = "删除字典")
    @OperationLog(module = "字典管理", operation = "删除字典", target = "sys_dict")
    @PreAuthorize("hasAuthority('admin:dict:delete')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        sysDictService.deleteDict(id);
        return Result.ok();
    }
}
