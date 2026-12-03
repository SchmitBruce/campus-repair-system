package com.repair.common;

/**
 * 工单优先级枚举。
 * code 与数据库 priority_level 字段及接口返回值一一对应。
 */
public enum PriorityLevel {

    LOW(1, "一般"),
    MEDIUM(2, "紧急"),
    HIGH(3, "特急");

    private final int code;
    private final String label;

    PriorityLevel(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }
}
