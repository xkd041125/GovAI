package com.govai.common;

public enum ErrorCode {
    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权，请先登录"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "数据冲突"),
    USERNAME_EXISTS(40901, "用户名已存在"),
    WRONG_PASSWORD(40101, "用户名或密码错误"),
    TOKEN_EXPIRED(40102, "登录已过期，请重新登录"),
    TOKEN_INVALID(40103, "无效的令牌"),
    INTERNAL_ERROR(500, "服务器内部错误"),
    AI_SERVICE_ERROR(50001, "AI服务调用失败，请稍后重试"),
    DATA_IMPORT_ERROR(50002, "数据导入失败");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
