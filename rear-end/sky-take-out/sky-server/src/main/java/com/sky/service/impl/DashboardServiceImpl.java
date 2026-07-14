package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sky.entity.Order;
import com.sky.entity.OrderDetail;
import com.sky.mapper.OrderDetailMapper;
import com.sky.mapper.OrderMapper;
import com.sky.entity.Review;
import com.sky.mapper.ReviewMapper;
import com.sky.service.DashboardService;
import com.sky.vo.dashboard.DashboardStatsVO;
import com.sky.vo.dashboard.DishRankingVO;
import com.sky.vo.dashboard.OrderStatusVO;
import com.sky.vo.dashboard.OrderTrendVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仪表盘服务实现
 * <p>
 * 实现管理端首页数据聚合：核心经营指标计算、订单趋势、菜品销量排名、
 * 告警数据、效率数据等，综合分析订单、评价等多维度数据。
 * </p>
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderDetailMapper orderDetailMapper;

    @Autowired
    private ReviewMapper reviewMapper;

    private static final Map<Integer, String> ORDER_STATUS_MAP = Map.of(
            1, "待付款",
            2, "待接单",
            3, "已接单",
            4, "配送中",
            5, "已完成",
            6, "已取消"
    );

    @Override
    public DashboardStatsVO getStats() {
        DashboardStatsVO vo = new DashboardStatsVO();

        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        LocalDateTime yesterdayStart = LocalDateTime.of(LocalDate.now().minusDays(1), LocalTime.MIN);
        LocalDateTime yesterdayEnd = LocalDateTime.of(LocalDate.now().minusDays(1), LocalTime.MAX);

        LambdaQueryWrapper<Order> todayWrapper = new LambdaQueryWrapper<>();
        todayWrapper.between(Order::getOrderTime, todayStart, todayEnd);
        List<Order> todayOrders = orderMapper.selectList(todayWrapper);

        LambdaQueryWrapper<Order> yesterdayWrapper = new LambdaQueryWrapper<>();
        yesterdayWrapper.between(Order::getOrderTime, yesterdayStart, yesterdayEnd);
        List<Order> yesterdayOrders = orderMapper.selectList(yesterdayWrapper);

        BigDecimal todayRevenue = todayOrders.stream()
                .filter(o -> o.getStatus() == 5)
                .map(Order::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        vo.setTodayRevenue(todayRevenue);

        BigDecimal yesterdayRevenue = yesterdayOrders.stream()
                .filter(o -> o.getStatus() == 5)
                .map(Order::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (yesterdayRevenue.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal trend = todayRevenue.subtract(yesterdayRevenue)
                    .divide(yesterdayRevenue, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(100));
            vo.setRevenueTrend(trend);
        } else {
            vo.setRevenueTrend(BigDecimal.ZERO);
        }

        vo.setTodayOrders(todayOrders.size());

        int yesterdayOrderCount = yesterdayOrders.size();
        if (yesterdayOrderCount > 0) {
            BigDecimal trend = new BigDecimal(todayOrders.size() - yesterdayOrderCount)
                    .divide(new BigDecimal(yesterdayOrderCount), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(100));
            vo.setOrdersTrend(trend);
        } else {
            vo.setOrdersTrend(BigDecimal.ZERO);
        }

        long todayCompletedCount = todayOrders.stream().filter(o -> o.getStatus() == 5).count();
        BigDecimal todayAvgOrder;
        if (todayCompletedCount > 0) {
            todayAvgOrder = todayRevenue.divide(new BigDecimal(todayCompletedCount), 2, RoundingMode.HALF_UP);
        } else {
            todayAvgOrder = BigDecimal.ZERO;
        }
        vo.setAvgOrderValue(todayAvgOrder);

        long yesterdayCompletedCount = yesterdayOrders.stream().filter(o -> o.getStatus() == 5).count();
        BigDecimal yesterdayAvgOrder;
        if (yesterdayCompletedCount > 0) {
            yesterdayAvgOrder = yesterdayRevenue.divide(new BigDecimal(yesterdayCompletedCount), 2, RoundingMode.HALF_UP);
        } else {
            yesterdayAvgOrder = BigDecimal.ZERO;
        }

        if (yesterdayAvgOrder.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal trend = todayAvgOrder.subtract(yesterdayAvgOrder)
                    .divide(yesterdayAvgOrder, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(100));
            vo.setAvgOrderTrend(trend);
        } else {
            vo.setAvgOrderTrend(BigDecimal.ZERO);
        }

        BigDecimal todayNetIncome = todayOrders.stream()
                .filter(o -> o.getStatus() == 5)
                .map(o -> o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        vo.setNetIncome(todayNetIncome);

        if (todayRevenue.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discount = todayRevenue.subtract(todayNetIncome);
            BigDecimal ratio = discount.divide(todayRevenue, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(100));
            vo.setDiscountRatio(ratio);
        } else {
            vo.setDiscountRatio(BigDecimal.ZERO);
        }

        BigDecimal yesterdayNetIncome = yesterdayOrders.stream()
                .filter(o -> o.getStatus() == 5)
                .map(o -> o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (yesterdayNetIncome.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal trend = todayNetIncome.subtract(yesterdayNetIncome)
                    .divide(yesterdayNetIncome, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(100));
            vo.setIncomeTrend(trend);
        } else {
            vo.setIncomeTrend(BigDecimal.ZERO);
        }
        vo.setGoodReviewRate(BigDecimal.ZERO);

        long todayRefunds = todayOrders.stream()
                .filter(o -> o.getRefundStatus() != null && o.getRefundStatus() > 0)
                .count();
        if (!todayOrders.isEmpty()) {
            BigDecimal rate = new BigDecimal(todayRefunds)
                    .divide(new BigDecimal(todayOrders.size()), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(100));
            vo.setRefundRate(rate);
        } else {
            vo.setRefundRate(BigDecimal.ZERO);
        }

        long yesterdayRefunds = yesterdayOrders.stream()
                .filter(o -> o.getRefundStatus() != null && o.getRefundStatus() > 0)
                .count();
        BigDecimal yesterdayRefundRate = BigDecimal.ZERO;
        if (yesterdayOrderCount > 0) {
            yesterdayRefundRate = new BigDecimal(yesterdayRefunds)
                    .divide(new BigDecimal(yesterdayOrderCount), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(100));
        }
        if (yesterdayRefundRate.compareTo(BigDecimal.ZERO) > 0) {
            vo.setRefundTrend(vo.getRefundRate().subtract(yesterdayRefundRate));
        } else {
            vo.setRefundTrend(BigDecimal.ZERO);
        }

        return vo;
    }

    @Override
    public List<OrderTrendVO> getOrderTrend(Integer days) {
        List<OrderTrendVO> result = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");

        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime dayEnd = LocalDateTime.of(date, LocalTime.MAX);

            LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
            wrapper.between(Order::getOrderTime, dayStart, dayEnd);
            List<Order> orders = orderMapper.selectList(wrapper);

            OrderTrendVO vo = new OrderTrendVO();
            vo.setDate(date.format(formatter));
            vo.setOrderCount(orders.size());
            vo.setAmount(orders.stream()
                    .map(Order::getAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .doubleValue());
            result.add(vo);
        }

        return result;
    }

    @Override
    public List<OrderStatusVO> getOrderStatus() {
        List<Order> pendingOrders = orderMapper.selectList(
                new LambdaQueryWrapper<Order>().in(Order::getStatus, 1, 2, 3, 4));

        Map<Integer, Long> statusCount = pendingOrders.stream()
                .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));

        List<OrderStatusVO> result = new ArrayList<>();
        for (Map.Entry<Integer, Long> entry : statusCount.entrySet()) {
            OrderStatusVO vo = new OrderStatusVO();
            vo.setStatus(entry.getKey());
            vo.setStatusName(ORDER_STATUS_MAP.getOrDefault(entry.getKey(), "未知状态"));
            vo.setCount(entry.getValue().intValue());
            result.add(vo);
        }

        return result;
    }

    @Override
    public List<DishRankingVO> getDishRanking() {
        LambdaQueryWrapper<Order> orderWrapper = new LambdaQueryWrapper<>();
        orderWrapper.eq(Order::getStatus, 5);
        List<Order> completedOrders = orderMapper.selectList(orderWrapper);

        if (completedOrders.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> orderIds = completedOrders.stream()
                .map(Order::getId)
                .collect(Collectors.toList());

        LambdaQueryWrapper<OrderDetail> detailWrapper = new LambdaQueryWrapper<>();
        detailWrapper.in(OrderDetail::getOrderId, orderIds);
        List<OrderDetail> orderDetails = orderDetailMapper.selectList(detailWrapper);

        Map<String, Integer> dishSales = orderDetails.stream()
                .collect(Collectors.groupingBy(
                        OrderDetail::getName,
                        Collectors.summingInt(OrderDetail::getNumber)
                ));

        List<DishRankingVO> result = dishSales.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .map(entry -> {
                    DishRankingVO vo = new DishRankingVO();
                    vo.setName(entry.getKey());
                    vo.setSales(entry.getValue());
                    return vo;
                })
                .collect(Collectors.toList());

        int rank = 1;
        for (DishRankingVO vo : result) {
            vo.setRank(rank++);
        }

        return result;
    }

    @Override
    public Map<String, Object> getAlertData() {
        Map<String, Object> data = new HashMap<>();

        LambdaQueryWrapper<Order> pendingWrapper = new LambdaQueryWrapper<>();
        pendingWrapper.eq(Order::getStatus, 2);
        long pendingOrders = orderMapper.selectCount(pendingWrapper);
        data.put("pendingOrders", pendingOrders);

        LambdaQueryWrapper<Order> refundWrapper = new LambdaQueryWrapper<>();
        refundWrapper.eq(Order::getRefundStatus, 0);
        long pendingRefunds = orderMapper.selectCount(refundWrapper);
        data.put("pendingRefunds", pendingRefunds);

        LambdaQueryWrapper<Order> urgentWrapper = new LambdaQueryWrapper<>();
        urgentWrapper.eq(Order::getStatus, 2).like(Order::getRemark, "加急");
        long urgentNotes = orderMapper.selectCount(urgentWrapper);
        data.put("urgentNotes", urgentNotes);

        return data;
    }

    @Override
    public Map<String, Object> getEfficiencyData() {
        Map<String, Object> data = new HashMap<>();

        LambdaQueryWrapper<Order> completedWrapper = new LambdaQueryWrapper<>();
        completedWrapper.eq(Order::getStatus, 5)
                .isNotNull(Order::getPickupTime)
                .isNotNull(Order::getOrderTime);
        List<Order> completedOrders = orderMapper.selectList(completedWrapper);

        if (!completedOrders.isEmpty()) {
            double avgCookMinutes = completedOrders.stream()
                    .filter(o -> o.getPickupTime() != null && o.getOrderTime() != null)
                    .mapToLong(o -> ChronoUnit.MINUTES.between(o.getOrderTime(), o.getPickupTime()))
                    .average()
                    .orElse(0.0);
            data.put("avgCookTime", Math.round(avgCookMinutes * 10.0) / 10.0);
        } else {
            data.put("avgCookTime", 0.0);
        }

        List<Order> deliveredOrders = completedOrders.stream()
                .filter(o -> o.getActualDeliveryTime() != null && o.getPickupTime() != null)
                .collect(Collectors.toList());

        if (!deliveredOrders.isEmpty()) {
            double avgDeliveryMinutes = deliveredOrders.stream()
                    .mapToLong(o -> ChronoUnit.MINUTES.between(o.getPickupTime(), o.getActualDeliveryTime()))
                    .average()
                    .orElse(0.0);
            data.put("avgDeliveryTime", Math.round(avgDeliveryMinutes * 10.0) / 10.0);
        } else {
            data.put("avgDeliveryTime", 0.0);
        }

        List<Order> timedOrders = completedOrders.stream()
                .filter(o -> o.getEstimatedDeliveryTime() != null && o.getActualDeliveryTime() != null)
                .collect(Collectors.toList());

        if (!timedOrders.isEmpty()) {
            long overtimeCount = timedOrders.stream()
                    .filter(o -> o.getActualDeliveryTime().isAfter(o.getEstimatedDeliveryTime()))
                    .count();
            double overtimeRate = (double) overtimeCount / timedOrders.size() * 100;
            data.put("overtimeRate", Math.round(overtimeRate * 10.0) / 10.0);
        } else {
            data.put("overtimeRate", 0.0);
        }

        return data;
    }

    @Override
    public List<Map<String, Object>> getBadDishRanking(Integer top) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<>();
        wrapper.le(Review::getRating, 2).isNotNull(Review::getDishId);
        List<Review> badReviews = reviewMapper.selectList(wrapper);

        Map<Long, List<Review>> dishReviewMap = badReviews.stream()
                .filter(r -> r.getDishId() != null)
                .collect(Collectors.groupingBy(Review::getDishId));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Long, List<Review>> entry : dishReviewMap.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("dishId", entry.getKey());
            item.put("badReviews", entry.getValue().size());
            result.add(item);
        }

        result.sort((a, b) -> ((Integer) b.get("badReviews")).compareTo((Integer) a.get("badReviews")));

        if (result.size() > top) {
            result = result.subList(0, top);
        }

        int rank = 1;
        for (Map<String, Object> item : result) {
            item.put("rank", rank++);
        }

        return result;
    }
}
