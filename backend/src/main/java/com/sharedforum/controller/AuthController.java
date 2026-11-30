package com.sharedforum.controller;

import com.sharedforum.common.Result;
import com.sharedforum.dto.LoginRequest;
import com.sharedforum.dto.PasswordResetCreateRequest;
import com.sharedforum.dto.RegisterRequest;
import com.sharedforum.service.AuthService;
import com.sharedforum.service.PasswordResetService;
import com.sharedforum.service.UserService;
import com.sharedforum.vo.LoginVO;
import com.sharedforum.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。
 */
@Tag(name = "认证", description = "注册、登录、当前用户")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService,
                          UserService userService,
                          PasswordResetService passwordResetService) {
        this.authService = authService;
        this.userService = userService;
        this.passwordResetService = passwordResetService;
    }

    @Operation(summary = "注册")
    @PostMapping("/register")
    public Result<LoginVO> register(@RequestBody @Valid RegisterRequest request) {
        return Result.success(authService.register(request));
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success();
    }

    @Operation(summary = "当前登录用户")
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.success(userService.getCurrentUserVO());
    }

    @Operation(summary = "提交密码重置申请")
    @PostMapping("/password-reset-requests")
    public Result<Void> passwordResetRequest(@RequestBody @Valid PasswordResetCreateRequest request) {
        passwordResetService.create(request);
        return Result.success();
    }
}
