package com.govai.controller;

import com.govai.common.Result;
import com.govai.dto.request.ChangePasswordRequest;
import com.govai.dto.request.ProfileUpdateRequest;
import com.govai.dto.response.DashboardDTO;
import com.govai.dto.response.UserProfileDTO;
import com.govai.security.SecurityUtils;
import com.govai.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@Tag(name = "用户管理", description = "个人画像、密码修改、工作台")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/profile")
    @Operation(summary = "获取个人画像")
    public Result<UserProfileDTO> getProfile() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(userService.getProfile(userId));
    }

    @PutMapping("/profile")
    @Operation(summary = "更新个人画像")
    public Result<Void> updateProfile(@Valid @RequestBody ProfileUpdateRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        userService.updateProfile(userId, req);
        return Result.success();
    }

    @PutMapping("/password")
    @Operation(summary = "修改密码")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        userService.changePassword(userId, req);
        return Result.success();
    }

    @GetMapping("/dashboard")
    @Operation(summary = "获取工作台概览")
    public Result<DashboardDTO> dashboard() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(userService.getDashboard(userId));
    }
}
