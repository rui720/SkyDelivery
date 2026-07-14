package com.sky.service.impl;

import com.sky.mapper.StatisticsMapper;
import com.sky.service.StatisticsService;
import com.sky.vo.statistics.DailyStatisticsVO;
import com.sky.vo.statistics.DishStatisticsVO;
import com.sky.vo.statistics.StatisticsResultVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据统计服务实现
 * <p>
 * 实现菜品销售统计和每日营业统计，支持按模式、日期范围、分类等多维度筛选。
 * 对缺失日期进行自动补零处理，保证统计数据的完整性。
 * </p>
 */
@Service
public class StatisticsServiceImpl implements StatisticsService {

    @Autowired
    private StatisticsMapper statisticsMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public StatisticsResultVO getStatistics(String mode, LocalDate startDate, LocalDate endDate,
                                            Integer type, Long categoryId, String keyword) {
        if (startDate == null) {
            startDate = LocalDate.now().minusDays(6);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        StatisticsResultVO result = new StatisticsResultVO();

        if ("single".equals(mode)) {
            List<DishStatisticsVO> dishList = statisticsMapper.selectDishStatistics(
                    startDate, endDate, type, categoryId, keyword);
            result.setDishList(dishList);
        } else if ("multiple".equals(mode)) {
            List<DailyStatisticsVO> dailyList = statisticsMapper.selectDailyStatistics(
                    startDate, endDate, type, categoryId, keyword);
            result.setDailyList(fillMissingDates(dailyList, startDate, endDate));
        } else {
            List<DishStatisticsVO> dishList = statisticsMapper.selectDishStatistics(
                    startDate, endDate, type, categoryId, keyword);
            List<DailyStatisticsVO> dailyList = statisticsMapper.selectDailyStatistics(
                    startDate, endDate, type, categoryId, keyword);
            result.setDishList(dishList);
            result.setDailyList(fillMissingDates(dailyList, startDate, endDate));
        }

        return result;
    }

    private List<DailyStatisticsVO> fillMissingDates(List<DailyStatisticsVO> data, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return data;
        }

        Map<String, DailyStatisticsVO> map = new LinkedHashMap<>();
        for (DailyStatisticsVO item : data) {
            map.put(item.getDate(), item);
        }

        List<DailyStatisticsVO> result = new ArrayList<>();
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            String dateStr = current.format(DATE_FMT);
            DailyStatisticsVO existing = map.get(dateStr);
            if (existing != null) {
                result.add(existing);
            } else {
                DailyStatisticsVO empty = new DailyStatisticsVO();
                empty.setDate(dateStr);
                empty.setTotalSales(0);
                empty.setTotalAmount(BigDecimal.ZERO);
                empty.setValidOrders(0);
                empty.setCancelledOrders(0);
                empty.setCompletionRate(BigDecimal.ZERO);
                result.add(empty);
            }
            current = current.plusDays(1);
        }

        return result;
    }
}