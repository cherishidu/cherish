package com.childcare.voice.controller;

import com.childcare.voice.dto.ApiResponse;
import com.childcare.voice.dto.LoginRequest;
import com.childcare.voice.dto.LoginResponse;
import com.childcare.voice.entity.User;
import com.childcare.voice.service.IAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 认证相关 API 接口
 */
@Tag(name = "认证管理", description = "用户登录、退出等认证相关接口")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final IAuthService authService;

    /**
     * 用户登录
     * 
     * @param loginRequest 登录请求
     * @return 登录响应，包含JWT token和用户信息
     */
    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@RequestBody LoginRequest loginRequest) {
        LoginResponse loginResponse = authService.login(loginRequest);
        return ApiResponse.success("登录成功", loginResponse);
    }
    
    /**
     * 用户退出
     * 
     * @return 退出响应
     */
    @Operation(summary = "用户退出")
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        authService.logout();
        return ApiResponse.success("退出成功");
    }
    
    /**
     * 刷新 Token
     * 
     * @return 新的JWT token
     */
    @Operation(summary = "刷新Token")
    @PostMapping("/refresh-token")
    public ApiResponse<LoginResponse> refreshToken() {
        LoginResponse loginResponse = authService.refreshToken();
        return ApiResponse.success("Token已刷新", loginResponse);
    }
    
    /**
     * 获取用户信息
     * 
     * @return 当前登录用户信息
     */
    @Operation(summary = "获取用户信息")
    @GetMapping("/user-info")
    public ApiResponse<User> getUserInfo() {
        User currentUser = authService.getCurrentUser();
        currentUser.setPassword(null);
        return ApiResponse.success("获取用户信息成功", currentUser);
    }
}
