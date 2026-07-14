package com.sky.constant;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 订单状态枚举
 * <p>
 * 定义订单的生命周期状态：待接单 -> 备餐中 -> 待取餐 -> 派送中 -> 已完成 / 已取消。
 * 使用 MyBatis-Plus 枚举存储特性，数据库存储 code 值，返回前端时也返回 code。
 * </p>
 */
//订单状态
public enum OrderStatus {
    PENDING(1, "待接单"),
    COOKING(2, "备餐中"),
    PICKUP(3, "待取餐"),
    DELIVERING(4, "派送中"),
    COMPLETED(5, "已完成"),
    CANCELLED(6, "已取消");

    @EnumValue  // 告诉MyBatis-Plus 存储到数据库时存储code字段即pending存储时存储1
    @JsonValue  // 返回给前端时，也是将code字段返回给前端
    private final Integer code;
    private final String desc;

    OrderStatus(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public Integer getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    // 根据 code 获取枚举
    public static OrderStatus fromCode(Integer code) {
        if (code == null) return null;
        for (OrderStatus status : OrderStatus.values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}