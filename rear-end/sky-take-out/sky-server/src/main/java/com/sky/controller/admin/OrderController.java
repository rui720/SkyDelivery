package com.sky.controller.admin;

import com.github.pagehelper.PageInfo;
import com.sky.annotation.OperationLog;
import com.sky.service.OrderService;
import com.sky.tool.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.sky.vo.order.OrderRecordVO;
import com.sky.vo.order.OrderStatusVO;
import com.sky.vo.order.OrderVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 管理端订单管理控制器
 * <p>
 * 提供管理端订单查询列表/详情、订单状态流转（接单/拒单/备餐完成/完成/取消）、
 * 订单归档记录查询、状态统计及退单/退款操作。
 * </p>
 */
@RestController
@RequestMapping("/api/order")
@Tag(name = "订单管理", description = "管理端订单查询、状态流转（接单/拒单/备餐/配送/退款）")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Operation(summary = "分页查询订单列表", description = "支持关键词、状态、日期、24小时内、退款状态等多条件筛选")
    @GetMapping("/page")
    public Result<PageInfo<OrderVO>> getOrderList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date,
            @RequestParam(required = false, defaultValue = "true") Boolean within24h,
            @RequestParam(required = false) Integer refundStatus) {
        PageInfo<OrderVO> orderList = orderService.getOrderListWithDetails(page, pageSize, keyword, status, date, within24h, refundStatus);
        return Result.success(orderList);
    }

    @Operation(summary = "查询订单详情")
    @GetMapping("/detail/{orderId}")
    public Result<OrderVO> getOrderDetail(@PathVariable Long orderId) {
        OrderVO order = orderService.getOrderWithDetailsById(orderId);
        return Result.success(order);
    }

    @Operation(summary = "查询订单状态统计", description = "统计待接单、备餐中、待取餐、派送中等各状态订单数量")
    @GetMapping("/status")
    public Result<OrderStatusVO> getOrderStatus(
            @RequestParam(required = false, defaultValue = "true") Boolean within24h) {
        return Result.success(orderService.getOrderStatusStatistics(within24h));
    }

    @OperationLog("接单")
    @PutMapping("/accept/{orderId}")
    public Result<String> acceptOrder(@PathVariable Long orderId) {
        orderService.acceptOrder(orderId);
        return Result.success("接单成功");
    }

    @OperationLog("拒单")
    @PutMapping("/reject/{orderId}")
    public Result<String> rejectOrder(@PathVariable Long orderId, @RequestBody java.util.Map<String, String> params) {
        String reason = params.get("reason");
        orderService.rejectOrder(orderId, reason);
        return Result.success("拒单成功");
    }

    @OperationLog("完成备餐")
    @PutMapping("/complete-cooking/{orderId}")
    public Result<String> completeCooking(@PathVariable Long orderId) {
        orderService.completeCooking(orderId);
        return Result.success("备餐完成");
    }

    @Operation(summary = "开始配送", description = "标记订单为派送中状态")
    @OperationLog("开始配送")
    @PutMapping("/start-delivery/{orderId}")
    public Result<String> startDelivery(@PathVariable Long orderId) {
        orderService.startDelivery(orderId);
        return Result.success("开始配送");
    }

    @Operation(summary = "完成配送", description = "标记订单为已完成状态")
    @OperationLog("完成配送")
    @PutMapping("/complete-delivery/{orderId}")
    public Result<String> completeDelivery(@PathVariable Long orderId) {
        orderService.completeDelivery(orderId);
        return Result.success("配送完成");
    }

    @OperationLog("同意退款")
    @PutMapping("/refund/approve/{orderId}")
    public Result<String> approveRefund(@PathVariable Long orderId) {
        orderService.approveRefund(orderId);
        return Result.success("退款已同意");
    }

    @OperationLog("骑手上门取货退款")
    @PutMapping("/refund/pickup/{orderId}")
    public Result<String> approveRefundWithPickup(@PathVariable Long orderId) {
        orderService.approveRefundWithPickup(orderId);
        return Result.success("已安排骑手上门取货");
    }

    @OperationLog("拒绝退款")
    @PutMapping("/refund/reject/{orderId}")
    public Result<String> rejectRefund(@PathVariable Long orderId, @RequestBody java.util.Map<String, String> params) {
        String reason = params.get("reason");
        orderService.rejectRefund(orderId, reason);
        return Result.success("退款已拒绝");
    }

    @OperationLog("退款回复")
    @Operation(summary = "商家回复退款申请", description = "商家对用户的退款申请进行回复反馈（非拒绝/同意，仅反馈说明）")
    @PutMapping("/refund/reply/{orderId}")
    public Result<String> replyRefund(@PathVariable Long orderId, @RequestBody java.util.Map<String, String> params) {
        String reply = params.get("reply");
        if (reply == null || reply.trim().isEmpty()) {
            return Result.error("回复内容不能为空");
        }
        orderService.replyRefund(orderId, reply.trim());
        return Result.success("回复成功");
    }

    @Operation(summary = "分页查询订单归档记录")
    @GetMapping("/record/page")
    public Result<PageInfo<OrderRecordVO>> getOrderRecordList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) Integer dishType) {
        PageInfo<OrderRecordVO> orderList = orderService.getOrderRecordList(page, pageSize, keyword, status, startDate, endDate, minAmount, maxAmount, dishType);
        return Result.success(orderList);
    }
}
