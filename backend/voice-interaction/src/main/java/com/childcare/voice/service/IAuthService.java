package com.childcare.voice.service;

import com.childcare.voice.dto.LoginRequest;
import com.childcare.voice.dto.LoginResponse;
import com.childcare.voice.entity.User;

/**
 * 认证服务接口
 */
public interface IAuthService {
    
    /**
     * 用户登录
     * 
     * @param loginRequest 登录请求
     * @return 登录响应
     */
    LoginResponse login(LoginRequest loginRequest);
    
    /**
     * 用户退出
     */
    void logout();
    
    /**
     * 刷新Token
     * 
     * @return 新的LoginResponse
     */
    LoginResponse refreshToken();
    
    /**
     * 获取当前认证用户信息
     * 
     * @return 用户信息
     */
    User getCurrentUser();
}
