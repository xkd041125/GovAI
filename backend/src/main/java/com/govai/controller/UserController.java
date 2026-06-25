package com.govai.controller;

import com.govai.common.Result;
import com.govai.dto.request.ChangePasswordRequest;
import com.govai.dto.request.ProfileUpdateRequest;
import com.govai.dto.response.DashboardDTO;
import com.govai.dto.response.UserProfileDTO;
import com.govai.exception.BusinessException;
import com.govai.common.ErrorCode;
import com.govai.security.SecurityUtils;
import com.govai.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;

@Slf4j
@RestController
@RequestMapping("/api/user")
@Tag(name = "用户管理", description = "个人画像、密码修改、工作台")
public class UserController {

    @Autowired
    private UserService userService;

    /** 允许上传的头像图片扩展名白名单 */
    private static final Set<String> ALLOWED_AVATAR_EXTS = Set.of("jpg", "jpeg", "png", "gif", "webp");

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

    @PostMapping("/avatar")
    @Operation(summary = "上传头像")
    public Result<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择图片");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "仅支持图片文件");
        }
        if (file.getSize() > 2 * 1024 * 1024) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "图片大小不能超过2MB");
        }
        try {
            String ext = "png";
            String original = file.getOriginalFilename();
            if (original != null && original.contains(".")) {
                ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase();
            }
            if (!ALLOWED_AVATAR_EXTS.contains(ext)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "仅支持 jpg/jpeg/png/gif/webp 格式图片");
            }
            String fileName = "avatar_" + userId + "_" + System.currentTimeMillis() + "." + ext;
            // 使用绝对路径，避免被 Tomcat 解析到临时目录
            Path dir = Paths.get(System.getProperty("user.dir"), "uploads", "avatars").toAbsolutePath();
            Files.createDirectories(dir);
            Path filePath = dir.resolve(fileName);
            file.transferTo(filePath.toFile());

            String url = "/uploads/avatars/" + fileName;
            // 更新用户头像
            ProfileUpdateRequest req = new ProfileUpdateRequest();
            req.setAvatarUrl(url);
            userService.updateProfile(userId, req);

            return Result.success(Map.of("url", url));
        } catch (IOException e) {
            log.error("头像上传失败: msg={}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "头像上传失败: " + e.getMessage());
        }
    }
}
