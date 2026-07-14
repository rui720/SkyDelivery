package com.sky.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sky.vo.user.UserOrderSubmitDTO;
import com.sky.vo.user.UserOrderVO;

/**
 * 用户端订单服务接口
 * <p>
 * 提供 C 端用户订单管理：下单、取消订单、查看订单列表/详情、再来一单、申请退款。
 * </p>
 */
public interface UserOrderService {

    Page<UserOrderVO> getOrderList(Long userId, Integer page, Integer pageSize, Integer status);

    UserOrderVO getOrderDetail(Long userId, Long orderId);

    Long submitOrder(Long userId, UserOrderSubmitDTO dto);

    void cancelOrder(Long userId, Long orderId);

    void repetitionOrder(Long userId, Long orderId);

    void applyRefund(Long userId, Long orderId, String reason, String images);

    Page<UserOrderVO> getRefundOrderList(Long userId, Integer page, Integer pageSize);
}
