package com.asset.controller.user;

import com.asset.common.PageResult;
import com.asset.common.Result;
import com.asset.dto.asset.UserApplyHistoryQueryDTO;
import com.asset.service.asset.UserApplyHistoryService;
import com.asset.vo.asset.UserApplyHistoryVO;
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
@RequestMapping("/user/apply-history")
public class UserHistoryController {
    private final UserApplyHistoryService userApplyHistoryService;

    @Operation(summary = "查询申请历史")
    @PreAuthorize("hasAuthority('user:history:view')")
    @GetMapping
    public Result<PageResult<UserApplyHistoryVO>> list(UserApplyHistoryQueryDTO query) {
        return Result.ok(userApplyHistoryService.pageHistory(query));
    }
}
