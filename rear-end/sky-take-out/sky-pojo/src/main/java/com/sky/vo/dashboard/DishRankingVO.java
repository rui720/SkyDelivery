package com.sky.vo.dashboard;

import lombok.Data;

/**
 * 菜品销量排名 VO
 * <p>
 * 管理端首页菜品销量排行榜中的单项数据，包含排名、名称和销量。
 * </p>
 */
@Data
public class DishRankingVO {
    private Integer rank;
    private String name;
    private Integer sales;
}
