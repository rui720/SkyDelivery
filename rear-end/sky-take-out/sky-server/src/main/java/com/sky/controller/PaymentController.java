package com.sky.controller;

import com.sky.service.PaymentService;
import com.sky.tool.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * 支付回调控制器
 * <p>
 * 处理支付宝支付成功后的异步回调通知和同步跳转，更新订单支付状态。
 * </p>
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "支付回调", description = "支付宝异步/同步回调、支付状态查询")
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(summary = "支付宝异步回调通知", description = "处理支付宝支付成功后的异步通知，更新订单支付状态")
    @PostMapping("/api/payment/alipay/notify")
    public void alipayNotify(HttpServletRequest request, HttpServletResponse response) {
        try {
            Map<String, String> params = getParamsFromRequest(request);

            boolean verified = paymentService.verifyCallback(params);
            if (!verified) {
                log.warn("支付宝回调验签失败");
                response.setContentType("text/html;charset=UTF-8");
                PrintWriter out = response.getWriter();
                out.print("failure");
                out.flush();
                return;
            }

            String outTradeNo = paymentService.processCallback(params);
            if (outTradeNo != null) {
                log.info("支付成功回调处理完成: {}", outTradeNo);
            }

            response.setContentType("text/html;charset=UTF-8");
            PrintWriter out = response.getWriter();
            out.print("success");
            out.flush();
        } catch (Exception e) {
            log.error("支付宝回调处理异常: {}", e.getMessage(), e);
            try {
                response.setContentType("text/html;charset=UTF-8");
                PrintWriter out = response.getWriter();
                out.print("failure");
                out.flush();
            } catch (Exception ignored) {
            }
        }
    }

    @Operation(summary = "支付宝同步回调")
    @GetMapping("/api/payment/alipay/return")
    public Result<String> alipayReturn(HttpServletRequest request) {
        Map<String, String> params = getParamsFromRequest(request);
        String outTradeNo = params.get("out_trade_no");
        String tradeNo = params.get("trade_no");
        String totalAmount = params.get("total_amount");

        log.info("支付宝同步返回: outTradeNo={}, tradeNo={}, amount={}", outTradeNo, tradeNo, totalAmount);
        return Result.success("支付成功，订单号: " + outTradeNo);
    }

    @Operation(summary = "查询支付状态")
    @PostMapping("/api/payment/query/{orderNo}")
    public Result<Boolean> queryPayment(@PathVariable String orderNo) {
        log.info("查询支付状态: {}", orderNo);
        boolean paid = paymentService.checkPaymentStatus(orderNo);
        return Result.success(paid);
    }

    @Operation(summary = "获取支付表单", description = "根据订单ID获取支付宝支付表单")
    @GetMapping("/api/user/payment/form/{orderId}")
    public Result<String> getPaymentForm(@PathVariable Long orderId) {
        log.info("获取支付表单: orderId={}", orderId);
        String form = paymentService.getPaymentFormByOrderId(orderId);
        if (form == null) {
            return Result.error("支付表单不存在");
        }
        return Result.success(form);
    }

    @Operation(summary = "查询订单支付状态")
    @GetMapping("/api/user/payment/status/{orderId}")
    public Result<Integer> getPaymentStatus(@PathVariable Long orderId) {
        log.info("查询订单支付状态: orderId={}", orderId);
        Integer status = paymentService.getPaymentStatus(orderId);
        return Result.success(status);
    }

    private Map<String, String> getParamsFromRequest(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> requestParams = request.getParameterMap();
        for (Iterator<String> iter = requestParams.keySet().iterator(); iter.hasNext(); ) {
            String name = iter.next();
            String[] values = requestParams.get(name);
            String valueStr = "";
            for (int i = 0; i < values.length; i++) {
                valueStr = (i == values.length - 1) ? valueStr + values[i] : valueStr + values[i] + ",";
            }
            params.put(name, valueStr);
        }
        return params;
    }
}