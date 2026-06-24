package com.govai.enums;

public enum CompetitionLevelEnum {
    低竞争("较低", 50),
    中等竞争("中等", 80),
    高竞争("较高", 120),
    极高竞争("极高", Integer.MAX_VALUE);

    private final String label;
    private final int threshold;

    CompetitionLevelEnum(String label, int threshold) {
        this.label = label;
        this.threshold = threshold;
    }

    public String getLabel() {
        return label;
    }

    public int getThreshold() {
        return threshold;
    }

    /**
     * 根据报录比判断竞争等级
     *
     * @param ratio 报录比
     * @return 对应的竞争等级
     */
    public static CompetitionLevelEnum fromRatio(Double ratio) {
        if (ratio == null) {
            return 低竞争;
        }
        for (CompetitionLevelEnum level : values()) {
            if (ratio <= level.getThreshold()) {
                return level;
            }
        }
        return 极高竞争;
    }
}
