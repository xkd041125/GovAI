package com.govai.common;

import java.util.List;

public class Constants {
    public static final String TOKEN_PREFIX = "Bearer ";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER = "USER";
    public static final String REDIS_TOKEN_PREFIX = "user:token:";
    public static final String REDIS_PROFILE_PREFIX = "user:profile:";
    public static final String REDIS_POSITIONS_CACHE = "positions:cache";
    public static final String REDIS_ANALYSIS_PREFIX = "analysis:";
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    /** JWT 过滤器跳过的公开路径（SecurityConfig 和 JwtAuthenticationFilter 共享） */
    public static final List<String> PUBLIC_PATHS = List.of(
            "/api/auth/**",
            "/api/health",
            "/api/internal/**",
            "/swagger-ui/**",
            "/v3/api-docs/**"
    );

    private Constants() {}
}
