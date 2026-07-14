package com.sky.vo.user;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

/**
 * 用户下单请求 DTO
 * <p>
 * C 端用户提交订单时使用的请求体，包含收货地址、支付方式、
 * 备注、订单商品列表及可选的优惠券 ID。
 * </p>
 */
@Data
public class UserOrderSubmitDTO {
    private Long addressBookId;
    private Integer payMethod;
    private String remark;
    private List<OrderItemDTO> items;
    private Long userCouponId;

    private String consignee;
    private String phone;
    private String address;
    private String userName;

    /** 前端计算好的订单总金额（含配送费和优惠后） */
    private BigDecimal amount;

    @Data
    public static class OrderItemDTO {
        private Long dishId;
        private Long setmealId;
        private String dishFlavor;
        private Integer number;
        private BigDecimal amount;
        private String name;
        private String image;
    }
}