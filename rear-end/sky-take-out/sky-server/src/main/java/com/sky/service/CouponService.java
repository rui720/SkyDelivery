package com.sky.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sky.entity.Coupon;
import com.sky.vo.coupon.CouponVO;
import com.sky.vo.coupon.UserCouponVO;

import java.util.List;

/**
 * 优惠券服务接口
 * <p>
 * 提供优惠券管理（创建、列表、状态变更）及用户领券/使用等功能。
 * </p>
 */
public interface CouponService extends IService<Coupon> {
    List<CouponVO> getCouponList();

    void createCoupon(Coupon coupon);

    void updateCouponStatus(Long couponId, Integer status);

    void updateCoupon(Coupon coupon);

    void deleteCoupon(Long id);

    List<UserCouponVO> getUserCoupons(Long userId, Integer status);

    void receiveCoupon(Long userId, Long couponId);

    /**
     * 自动领取可用优惠券
     * 检查所有启用中、有效期内、有库存的券，当前用户未领取过的自动领取
     * @return 本次新领取的优惠券名称列表
     */
    List<String> autoReceiveCoupons(Long userId);

    Long getUsableCouponId(Long userId, Long couponId);
}
