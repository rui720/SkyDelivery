package com.sky.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.entity.Rider;
import com.sky.vo.rider.RiderInfoVO;
import com.sky.vo.rider.RiderOrderVO;
import com.sky.vo.rider.RiderStatVO;

import java.util.Map;

/**
 * 骑手服务接口
 * <p>
 * 提供骑手信息管理、在线状态管理、接单/取餐/送达等配送流程控制、
 * 统计数据及收入查看等功能。
 * </p>
 */
public interface RiderService extends IService<Rider> {

    void createRider(String username, String name, String phone, String password, String sex, String idNumber);

    void updateRider(Long id, String username, String name, String phone, String password, String sex, String idNumber);

    void deleteRider(Long id);

    RiderInfoVO getRiderInfo(Long riderId);

    void updateRiderStatus(Long riderId, Integer status);

    RiderStatVO getRiderStat(Long riderId);

    Page<RiderOrderVO> getAvailableOrders(Integer page, Integer pageSize);

    Page<RiderOrderVO> getMyOrders(Long riderId, Integer page, Integer pageSize, Integer deliveryStatus);

    RiderOrderVO getOrderDetail(Long orderId);

    void acceptOrder(Long riderId, Long orderId);

    void pickupOrder(Long riderId, Long orderId);

    void deliverOrder(Long riderId, Long orderId);

    void completeOrder(Long riderId, Long orderId);

    void updateLocation(Long riderId, Double lng, Double lat);

    Map<String, Object> getRiderLocationByOrderId(Long orderId);

    Map<String, Object> getUserDeliveryLocation(Long orderId);

    Map<String, Object> getRiderIncome(Long riderId);

    void reportException(Long riderId, Long orderId, Integer type, String description, String images);

    // ==================== 退款取货 ====================

    Page<RiderOrderVO> getRefundPickupOrders(Integer page, Integer pageSize);

    Page<RiderOrderVO> getMyRefundPickupOrders(Long riderId, Integer page, Integer pageSize);

    void acceptRefundPickup(Long riderId, Long orderId);

    void pickupRefundOrder(Long riderId, Long orderId);

    void completeRefundPickup(Long riderId, Long orderId);

    void updateRiderProfile(Long riderId, Map<String, String> params);

    void withdraw(Long riderId, java.math.BigDecimal amount);

    void saveOrUpdateByExcel(String username, String name, String phone, String sex);
}
