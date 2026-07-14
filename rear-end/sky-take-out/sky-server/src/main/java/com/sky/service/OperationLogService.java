package com.sky.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.OperationLog;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志服务接口
 * <p>
 * 提供操作日志的保存和查询功能。
 * </p>
 */
public interface OperationLogService {

    /**
     * 保存操作日志
     */
    void save(OperationLog operationLog);

    /**
     * 分页查询操作日志
     *
     * @param page     页码
     * @param pageSize 每页大小
     * @param module   模块名称（可选过滤）
     * @param type     操作类型（可选过滤）
     * @param keyword  关键字（可选，匹配操作名称）
     * @param start    开始时间（可选）
     * @param end      结束时间（可选）
     * @return 分页结果
     */
    Page<OperationLog> pageQuery(int page, int pageSize, String module, String type,
                                  String keyword, LocalDateTime start, LocalDateTime end);

    /**
     * 获取所有已记录的模块名称列表
     */
    List<String> listModules();
}