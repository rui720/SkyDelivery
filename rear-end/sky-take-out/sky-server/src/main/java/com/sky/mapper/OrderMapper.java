package com.sky.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sky.entity.Order;
import com.sky.vo.order.OrderRecordVO;
import com.sky.vo.order.OrderStatusVO;
import com.sky.vo.order.OrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 订单 Mapper 接口
 * <p>
 * 提供订单数据访问，包含订单列表及详情联表查询、订单状态统计、
 * 订单记录归档查询及相关统计/趋势数据查询。
 * </p>
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {
    List<OrderVO> selectOrderListWithDetails(@Param("keyword") String keyword,
                                             @Param("status") Integer status,
                                             @Param("date") LocalDate date,
                                             @Param("within24h") Boolean within24h,
                                             @Param("refundStatus") Integer refundStatus);

    OrderVO selectOrderWithDetailsById(@Param("orderId") Long orderId);

    OrderStatusVO getOrderStatusStatistics(@Param("within24h") Boolean within24h);

    List<OrderRecordVO> selectOrderRecordList(@Param("keyword") String keyword,
                                              @Param("status") Integer status,
                                              @Param("startDate") LocalDate startDate,
                                              @Param("endDate") LocalDate endDate,
                                              @Param("minAmount") BigDecimal minAmount,
                                              @Param("maxAmount") BigDecimal maxAmount,
                                              @Param("dishType") Integer dishType);
}
