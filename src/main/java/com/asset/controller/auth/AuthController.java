package com.asset.controller.auth;

import com.asset.common.Result;
import com.asset.dto.auth.ChangePasswordDTO;
import com.asset.dto.auth.LoginDTO;
import com.asset.dto.auth.RegisterDTO;
import com.asset.service.auth.AuthService;
import com.asset.vo.auth.AuthUserInfoVO;
import com.asset.vo.auth.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO body, HttpServletRequest request) {
        return Result.ok(authService.login(body, request));
    }

    @Operation(summary = "注册")
    @PostMapping("/register")
    public Result<LoginVO> register(@Valid @RequestBody RegisterDTO body, HttpServletRequest request) {
        return Result.ok(authService.register(body, request));
    }

    @Operation(summary = "当前用户信息")
    @GetMapping("/info")
    public Result<AuthUserInfoVO> info() {
        return Result.ok(authService.getCurrentUserInfo());
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO body) {
        authService.changePassword(body);
        return Result.ok();
    }

    @Operation(summary = "刷新 Token")
    @PostMapping("/refresh")
    public Result<LoginVO> refresh() {
        return Result.ok(authService.refresh());
    }
}
