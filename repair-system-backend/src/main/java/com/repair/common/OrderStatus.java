package com.repair.common;

import java.util.Optional;

/**
 * 工单状态枚举。
 * code 与数据库 status 字段及接口返回值一一对应，避免业务代码中出现状态魔法数字。
 */
public enum OrderStatus {

    PENDING(0, "待受理"),
    ACCEPTED(1, "已受理"),
    PROCESSING(2, "处理中"),
    COMPLETED(3, "已完成"),
    EVALUATED(4, "已评价"),
    CANCELLED(5, "已取消");

    private final int code;
    private final String label;

    OrderStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /**
     * 根据状态码获取中文描述，未知或 null 返回“未知”。
     */
    public static String labelOf(Integer code) {
        return fromCode(code).map(OrderStatus::getLabel).orElse("未知");
    }

    /**
     * 根据状态码查找枚举，未知或 null 返回 Optional.empty()。
     */
    public static Optional<OrderStatus> fromCode(Integer code) {
        if (code == null) {
            return Optional.empty();
        }
        for (OrderStatus status : values()) {
            if (status.code == code) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}
