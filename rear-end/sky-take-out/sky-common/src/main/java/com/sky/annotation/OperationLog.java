package com.sky.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解
 * <p>
 * 标注在 Controller 方法上，由 {@code OperationLogAspect} 切面自动记录
 * 接口请求的 URL、方法名、参数、耗时等信息，并持久化到数据库。
 * </p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {

    /** 操作名称，如"新增菜品"、"接单"、"删除员工" */
    String value() default "";

    /** 模块名称，如"菜品管理"、"订单管理"、"员工管理"，为空时由切面自动推断 */
    String module() default "";

    /** 操作类型：CREATE/UPDATE/DELETE/QUERY/OTHER，为空时由切面自动推断 */
    String type() default "";
}