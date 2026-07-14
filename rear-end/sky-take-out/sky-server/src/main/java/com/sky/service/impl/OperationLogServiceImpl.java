package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.entity.OperationLog;
import com.sky.mapper.OperationLogMapper;
import com.sky.service.OperationLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 操作日志服务实现
 * <p>
 * 提供操作日志的持久化保存和分页查询。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {

    private final OperationLogMapper operationLogMapper;

    @Override
    public void save(OperationLog operationLog) {
        try {
            operationLogMapper.insert(operationLog);
        } catch (Exception e) {
            log.error("保存操作日志失败: {}", e.getMessage());
        }
    }

    @Override
    public Page<OperationLog> pageQuery(int page, int pageSize, String module, String type,
                                         String keyword, LocalDateTime start, LocalDateTime end) {
        Page<OperationLog> pageObj = new Page<>(page, pageSize);

        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(OperationLog::getCreateTime);

        if (module != null && !module.isEmpty()) {
            wrapper.eq(OperationLog::getModule, module);
        }
        if (type != null && !type.isEmpty()) {
            wrapper.eq(OperationLog::getType, type);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(OperationLog::getOperation, keyword);
        }
        if (start != null) {
            wrapper.ge(OperationLog::getCreateTime, start);
        }
        if (end != null) {
            wrapper.le(OperationLog::getCreateTime, end);
        }

        return operationLogMapper.selectPage(pageObj, wrapper);
    }

    @Override
    public List<String> listModules() {
        return operationLogMapper.selectList(
                new LambdaQueryWrapper<OperationLog>()
                        .select(OperationLog::getModule)
                        .isNotNull(OperationLog::getModule)
                        .ne(OperationLog::getModule, "")
                        .groupBy(OperationLog::getModule)
        ).stream().map(OperationLog::getModule).collect(Collectors.toList());
    }
}