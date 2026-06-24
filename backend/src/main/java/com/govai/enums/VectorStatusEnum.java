package com.govai.enums;

public enum VectorStatusEnum {
    PENDING("待处理"),
    PROCESSED("已处理"),
    FAILED("处理失败");

    private final String description;

    VectorStatusEnum(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
