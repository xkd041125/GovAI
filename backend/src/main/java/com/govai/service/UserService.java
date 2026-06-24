package com.govai.service;

import com.govai.dto.request.ChangePasswordRequest;
import com.govai.dto.request.LoginRequest;
import com.govai.dto.request.ProfileUpdateRequest;
import com.govai.dto.request.RegisterRequest;
import com.govai.dto.response.DashboardDTO;
import com.govai.dto.response.LoginResponse;
import com.govai.dto.response.UserProfileDTO;

public interface UserService {

    /**
     * 用户注册
     */
    LoginResponse register(RegisterRequest req);

    /**
     * 用户登录
     */
    LoginResponse login(LoginRequest req);

    /**
     * 刷新Token
     */
    LoginResponse refreshToken(String refreshToken);

    /**
     * 获取用户画像
     */
    UserProfileDTO getProfile(Long userId);

    /**
     * 更新用户画像
     */
    void updateProfile(Long userId, ProfileUpdateRequest req);

    /**
     * 修改密码
     */
    void changePassword(Long userId, ChangePasswordRequest req);

    /**
     * 获取工作台概览数据
     */
    DashboardDTO getDashboard(Long userId);
}
