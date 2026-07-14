package com.sky.aspect;

import com.sky.annotation.OperationLog;
import com.sky.service.OperationLogService;
import com.sky.util.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * 操作日志切面
 * <p>
 * 通过 AOP 拦截 {@link OperationLog} 注解，
 * 自动记录接口请求的 URL、方法名、参数、耗时等信息，
 * 同时持久化到数据库 {@code operation_log} 表，支持管理端审计查询。
 * </p>
 */
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class OperationLogAspect {

    private final OperationLogService operationLogService;

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        long startTime = System.currentTimeMillis();

        String operation = operationLog.value();
        if (operation.isEmpty()) {
            operation = joinPoint.getSignature().getName();
        }

        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = ((MethodSignature) joinPoint.getSignature()).getMethod().getName();
        String params = filterParams(joinPoint.getArgs());

        HttpServletRequest request = getCurrentRequest();
        String ip = request != null ? request.getRemoteAddr() : "unknown";
        String uri = request != null ? request.getRequestURI() : "unknown";

        // 自动推断模块和操作类型（注解未指定时）
        String module = operationLog.module();
        if (module.isEmpty()) {
            module = inferModule(className);
        }
        String type = operationLog.type();
        if (type.isEmpty()) {
            type = inferType(operation);
        }

        Object result;
        String errorMsg = null;
        Integer status = 1;

        try {
            result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - startTime;
            log.info("[操作日志] {} | {}.{} | 参数: {} | IP: {} | URI: {} | 耗时: {}ms | 结果: 成功",
                    operation, className, methodName, params, ip, uri, duration);

            // 持久化到数据库（异步不影响主流程）
            saveLog(operation, module, type, className, methodName, params, ip, uri, duration, status, errorMsg);
            return result;
        } catch (Throwable e) {
            long duration = System.currentTimeMillis() - startTime;
            status = 0;
            errorMsg = e.getMessage();
            log.warn("[操作日志] {} | {}.{} | 参数: {} | IP: {} | URI: {} | 耗时: {}ms | 结果: 失败 - {}",
                    operation, className, methodName, params, ip, uri, duration, errorMsg);

            // 失败也保存日志
            saveLog(operation, module, type, className, methodName, params, ip, uri, duration, status, errorMsg);
            throw e;
        }
    }

    private void saveLog(String operation, String module, String type, String className,
                          String methodName, String params, String ip, String uri,
                          long duration, int status, String errorMsg) {
        try {
            com.sky.entity.OperationLog logEntity = com.sky.entity.OperationLog.builder()
                    .operation(truncate(operation, 100))
                    .module(truncate(module, 50))
                    .type(truncate(type, 20))
                    .className(truncate(className, 200))
                    .methodName(truncate(methodName, 100))
                    .params(truncate(params, 2000))
                    .ip(truncate(ip, 50))
                    .uri(truncate(uri, 200))
                    .duration(duration)
                    .status(status)
                    .errorMsg(truncate(errorMsg, 500))
                    .operatorId(SecurityUtils.getCurrentUserId())
                    .operatorName(SecurityUtils.getCurrentName())
                    .createTime(LocalDateTime.now())
                    .build();
            operationLogService.save(logEntity);
        } catch (Exception e) {
            log.warn("保存操作日志到数据库失败: {}", e.getMessage());
        }
    }

    /**
     * 从类名推断模块名称
     */
    private String inferModule(String className) {
        if (className.contains("Dish")) return "菜品管理";
        if (className.contains("Setmeal")) return "套餐管理";
        if (className.contains("Category")) return "分类管理";
        if (className.contains("Order")) return "订单管理";
        if (className.contains("Employee") || className.contains("Auth")) return "员工管理";
        if (className.contains("Coupon")) return "优惠券管理";
        if (className.contains("Notice")) return "公告管理";
        if (className.contains("Review")) return "评价管理";
        if (className.contains("Flavor")) return "口味管理";
        if (className.contains("Rider")) return "骑手管理";
        if (className.contains("Shop")) return "店铺管理";
        if (className.contains("User")) return "用户管理";
        return "其他";
    }

    /**
     * 从操作名称推断操作类型
     */
    private String inferType(String operation) {
        if (operation.contains("新增") || operation.contains("创建") || operation.contains("添加")) return "CREATE";
        if (operation.contains("编辑") || operation.contains("修改") || operation.contains("更新") || operation.contains("设置")) return "UPDATE";
        if (operation.contains("删除") || operation.contains("批量删除")) return "DELETE";
        if (operation.contains("查询") || operation.contains("分页") || operation.contains("详情")) return "QUERY";
        if (operation.contains("切换") || operation.contains("启用") || operation.contains("禁用")) return "UPDATE";
        if (operation.contains("接单") || operation.contains("拒单") || operation.contains("完成") || operation.contains("配送")) return "UPDATE";
        return "OTHER";
    }

    /**
     * 截断字符串到指定长度
     */
    private String truncate(String str, int maxLength) {
        if (str == null) return null;
        if (str.length() <= maxLength) return str;
        return str.substring(0, maxLength);
    }

    private String filterParams(Object[] args) {
        if (args == null || args.length == 0) return "无";
        String raw = Arrays.toString(args);
        raw = raw.replaceAll("(phone['\"]?\\s*[:=]\\s*['\"]?)\\d{3}\\d{4}(\\d{4})", "$1***$2");
        raw = raw.replaceAll("(password['\"]?\\s*[:=]\\s*['\"]?)[^,\\]\"'}]+", "$1****");
        raw = raw.replaceAll("(idNumber['\"]?\\s*[:=]\\s*['\"]?)\\d{6}\\d{8}(\\d{4})", "$1********$2");
        raw = raw.replaceAll("(id_number['\"]?\\s*[:=]\\s*['\"]?)\\d{6}\\d{8}(\\d{4})", "$1********$2");
        raw = raw.replaceAll("(token['\"]?\\s*[:=]\\s*['\"]?)[^,\\]\"'}]+", "$1****");
        if (raw.length() > 500) {
            return raw.substring(0, 500) + "...";
        }
        return raw;
    }

    private HttpServletRequest getCurrentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }
}