package com.sky.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 操作日志实体
 * <p>
 * 由 {@code OperationLogAspect} 切面自动记录并持久化，
 * 管理端可通过日志管理页面查询审计。
 * </p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("operation_log")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 操作名称，如"新增菜品" */
    private String operation;

    /** 模块名称，如"菜品管理" */
    private String module;

    /** 操作类型：CREATE/UPDATE/DELETE/QUERY/OTHER */
    private String type;

    /** 类名 */
    private String className;

    /** 方法名 */
    private String methodName;

    /** 请求参数（脱敏后） */
    private String params;

    /** 请求 IP */
    private String ip;

    /** 请求 URI */
    private String uri;

    /** 耗时(ms) */
    private Long duration;

    /** 状态 1成功 0失败 */
    private Integer status;

    /** 错误信息 */
    private String errorMsg;

    /** 操作人 ID */
    private Long operatorId;

    /** 操作人名称 */
    private String operatorName;

    /** 操作时间 */
    private LocalDateTime createTime;
}