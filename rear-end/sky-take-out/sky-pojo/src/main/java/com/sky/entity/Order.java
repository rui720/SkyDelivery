package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体类
 * <p>
 * 核心业务实体，记录一笔订单的完整信息。包含订单编号、下单用户、收货地址、
 * 支付方式、订单状态、金额明细、取消/拒单原因等。
 * 状态流转：待接单 -> 备餐中 -> 待取餐 -> 派送中 -> 已完成 / 已取消。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("`orders`")
public class Order {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @NotNull(message = "订单编号不能为空")
    @Size(max = 50, message = "订单编号长度不能超过50")
    private String number;

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "地址ID不能为空")
    private Long addressBookId;

    private LocalDateTime orderTime;
    private LocalDateTime checkoutTime;
    private Integer payMethod;
    private Integer status;

    @NotNull(message = "订单金额不能为空")
    @Digits(integer = 8, fraction = 2, message = "金额格式不正确")
    private BigDecimal amount;

    @Size(max = 200, message = "备注长度不能超过200")
    private String remark;

    @Size(max = 20, message = "收货手机号长度不能超过20")
    private String phone;

    @Size(max = 200, message = "收货地址长度不能超过200")
    private String address;

    @Size(max = 50, message = "用户名长度不能超过50")
    private String userName;

    @Size(max = 50, message = "收货人长度不能超过50")
    private String consignee;

    @Size(max = 200, message = "取消原因长度不能超过200")
    private String cancelReason;

    @Size(max = 200, message = "拒单原因长度不能超过200")
    private String rejectionReason;

    private Integer refundStatus;

    @Size(max = 500, message = "退款原因长度不能超过500")
    private String refundReason;

    @Size(max = 2000, message = "退款凭证图片长度不能超过2000")
    private String refundImages;

    /** 退款类型：0-仅退款 1-退款+退货（骑手上门取货） */
    private Integer refundType;

    /** 退款取货状态：0-待骑手接单 1-骑手已接单 2-骑手已取货 3-商家确认收货 */
    private Integer refundPickupStatus;

    /** 退款取货骑手ID */
    private Long refundPickupRiderId;

    /** 退款完成时间 */
    private LocalDateTime refundCompletedTime;

    /** 商家对退款申请的回复反馈 */
    @Size(max = 500, message = "退款回复长度不能超过500")
    private String refundReply;

    private Integer deliveryStatus;
    private Long riderId;
    private LocalDateTime estimatedDeliveryTime;
    private LocalDateTime actualDeliveryTime;
    private LocalDateTime pickupTime;
    private LocalDateTime payTime;

    @Size(max = 100, message = "交易号长度不能超过100")
    private String tradeNo;

    private String paymentForm;

    /** 商品总金额（不含配送费） */
    private BigDecimal dishesAmount;

    /** 配送费 */
    private BigDecimal deliveryFee;

    /** 优惠金额 */
    private BigDecimal discountAmount;

    /** 使用的优惠券ID */
    private Long userCouponId;
}