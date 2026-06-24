package com.govai.enums;

public enum EducationEnum {
    ZHUANKE("专科", 1),
    BENKE("本科", 2),
    SHUOSHI("硕士", 3),
    BOSHI("博士", 4);

    private final String label;
    private final int level;

    EducationEnum(String label, int level) {
        this.label = label;
        this.level = level;
    }

    public String getLabel() {
        return label;
    }

    public int getLevel() {
        return level;
    }

    public static EducationEnum fromLabel(String label) {
        for (EducationEnum e : values()) {
            if (e.getLabel().equals(label)) {
                return e;
            }
        }
        throw new IllegalArgumentException("未知学历: " + label);
    }

    /**
     * 比较两个学历的高低
     *
     * @param edu1 第一个学历标签
     * @param edu2 第二个学历标签
     * @return 正数表示 edu1 > edu2，负数表示 edu1 < edu2，0 表示相等
     */
    public static int compareLevel(String edu1, String edu2) {
        return fromLabel(edu1).getLevel() - fromLabel(edu2).getLevel();
    }
}
