package com.sky.mapper;

import com.sky.vo.statistics.DailyStatisticsVO;
import com.sky.vo.statistics.DishStatisticsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 统计 Mapper 接口
 * <p>
 * 提供数据统计查询，包含菜品销售统计和每日营业统计，
 * 支持按日期范围、类型、分类等维度筛选。
 * </p>
 */
@Mapper
public interface StatisticsMapper {

    List<DishStatisticsVO> selectDishStatistics(@Param("startDate") LocalDate startDate,
                                                @Param("endDate") LocalDate endDate,
                                                @Param("type") Integer type,
                                                @Param("categoryId") Long categoryId,
                                                @Param("keyword") String keyword);

    List<DailyStatisticsVO> selectDailyStatistics(@Param("startDate") LocalDate startDate,
                                                  @Param("endDate") LocalDate endDate,
                                                  @Param("type") Integer type,
                                                  @Param("categoryId") Long categoryId,
                                                  @Param("keyword") String keyword);
}
