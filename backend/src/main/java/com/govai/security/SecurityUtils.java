package com.govai.security;

import com.govai.common.Constants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Slf4j
public class SecurityUtils {

    private static final ThreadLocal<Long> CURRENT_USER_ID = new ThreadLocal<>();

    private SecurityUtils() {}

    /**
     * 设置当前用户ID（由JwtAuthenticationFilter调用）
     */
    public static void setCurrentUserId(Long userId) {
        CURRENT_USER_ID.set(userId);
    }

    /**
     * 获取当前登录用户ID
     */
    public static Long getCurrentUserId() {
        Long userId = CURRENT_USER_ID.get();
        if (userId != null) {
            return userId;
        }
        // fallback: 从SecurityContext中获取
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            Object principal = authentication.getPrincipal();
            if (principal instanceof org.springframework.security.core.userdetails.User user) {
                // 从request attribute中获取userId
                // 实际userId需要通过JWT中的claims获取
            }
        }
        return null;
    }

    /**
     * 获取当前用户名
     */
    public static String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getName();
        }
        return null;
    }

    /**
     * 获取当前用户角色
     */
    public static String getCurrentRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getAuthorities().stream()
                    .map(a -> a.getAuthority().replace("ROLE_", ""))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    /**
     * 判断当前用户是否为管理员
     */
    public static boolean isAdmin() {
        return Constants.ROLE_ADMIN.equals(getCurrentRole());
    }

    /**
     * 清理当前线程的用户ID（由JwtAuthenticationFilter在请求结束时调用）
     */
    public static void clear() {
        CURRENT_USER_ID.remove();
    }
}
