package com.sky.vo.statistics;

import lombok.Data;
import java.util.List;

/**
 * 统计数据聚合响应 VO
 * <p>
 * 管理端数据统计的聚合结果，包含菜品统计列表和每日统计列表。
 * </p>
 */
@Data
public class StatisticsResultVO {
    private List<DishStatisticsVO> dishList;
    private List<DailyStatisticsVO> dailyList;
}
