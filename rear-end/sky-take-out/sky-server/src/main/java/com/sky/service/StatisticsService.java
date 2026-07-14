package com.sky.service;

import com.sky.vo.statistics.DailyStatisticsVO;
import com.sky.vo.statistics.DishStatisticsVO;
import com.sky.vo.statistics.StatisticsResultVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 数据统计服务接口
 * <p>
 * 提供菜品销售统计和每日营业统计，支持多维度筛选。
 * </p>
 */
public interface StatisticsService {
    StatisticsResultVO getStatistics(String mode, LocalDate startDate, LocalDate endDate,
                                     Integer type, Long categoryId, String keyword);
}
