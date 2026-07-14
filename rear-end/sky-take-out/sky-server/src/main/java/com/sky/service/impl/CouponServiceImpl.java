package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.entity.Coupon;
import com.sky.entity.UserCoupon;
import com.sky.mapper.CouponMapper;
import com.sky.mapper.UserCouponMapper;
import com.sky.service.CouponService;
import com.sky.vo.coupon.CouponVO;
import com.sky.vo.coupon.UserCouponVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import com.sky.exception.BusinessException;

/**
 * 优惠券服务实现
 * <p>
 * 实现优惠券管理（创建、列表、状态变更）及用户领券/使用等功能。
 * </p>
 */
@Service
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon> implements CouponService {

    @Autowired
    private UserCouponMapper userCouponMapper;

    /** 自动领取优惠券的锁，按 userId 分段 */
    private final java.util.concurrent.ConcurrentHashMap<Long, java.util.concurrent.locks.ReentrantLock> lockMap = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public List<CouponVO> getCouponList() {
        List<Coupon> list = this.list(new LambdaQueryWrapper<Coupon>().orderByDesc(Coupon::getCreateTime));
        return list.stream().map(c -> {
            CouponVO vo = new CouponVO();
            BeanUtils.copyProperties(c, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public void createCoupon(Coupon coupon) {
        coupon.setRemainCount(coupon.getTotalCount());
        coupon.setCreateTime(LocalDateTime.now());
        this.save(coupon);
    }

    @Override
    public void updateCouponStatus(Long couponId, Integer status) {
        Coupon coupon = this.getById(couponId);
        if (coupon == null) throw new BusinessException("优惠券不存在");
        coupon.setStatus(status);
        this.updateById(coupon);
    }

    @Override
    public void updateCoupon(Coupon coupon) {
        Coupon existing = this.getById(coupon.getId());
        if (existing == null) throw new BusinessException("优惠券不存在");
        // 不修改剩余数量和创建时间
        coupon.setRemainCount(existing.getRemainCount());
        coupon.setCreateTime(existing.getCreateTime());
        this.updateById(coupon);
    }

    @Override
    public void deleteCoupon(Long id) {
        Coupon coupon = this.getById(id);
        if (coupon == null) throw new BusinessException("优惠券不存在");
        this.removeById(id);
    }

    @Override
    public List<UserCouponVO> getUserCoupons(Long userId, Integer status) {
        LambdaQueryWrapper<UserCoupon> wrapper = new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .orderByDesc(UserCoupon::getCreateTime);
        if (status != null) wrapper.eq(UserCoupon::getStatus, status);

        List<UserCoupon> userCoupons = userCouponMapper.selectList(wrapper);
        return userCoupons.stream().map(uc -> {
            UserCouponVO vo = new UserCouponVO();
            BeanUtils.copyProperties(uc, vo);
            Coupon coupon = this.getById(uc.getCouponId());
            if (coupon != null) {
                vo.setCouponName(coupon.getName());
                vo.setType(coupon.getType());
                vo.setDiscount(coupon.getDiscount());
                vo.setMinAmount(coupon.getMinAmount());
                vo.setStartTime(coupon.getStartTime());
                vo.setEndTime(coupon.getEndTime());
            }
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public void receiveCoupon(Long userId, Long couponId) {
        ReentrantLock lock = lockMap.computeIfAbsent(userId, k -> new ReentrantLock());
        lock.lock();
        try {
            doReceiveCoupon(userId, couponId);
        } finally {
            lock.unlock();
            if (!lock.hasQueuedThreads()) {
                lockMap.remove(userId);
            }
        }
    }

    private void doReceiveCoupon(Long userId, Long couponId) {
        Coupon coupon = this.getById(couponId);
        if (coupon == null) throw new BusinessException("优惠券不存在");
        if (coupon.getStatus() != 1) throw new BusinessException("优惠券未上架");
        if (coupon.getRemainCount() <= 0) throw new BusinessException("优惠券已领完");
        if (coupon.getEndTime().isBefore(LocalDateTime.now())) throw new BusinessException("优惠券已过期");

        long count = userCouponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getCouponId, couponId));
        if (count >= coupon.getPerLimit()) throw new BusinessException("已达到领取上限");

        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(couponId);
        userCoupon.setStatus(0);
        userCoupon.setCreateTime(LocalDateTime.now());
        userCouponMapper.insert(userCoupon);

        coupon.setRemainCount(coupon.getRemainCount() - 1);
        this.updateById(coupon);
    }

    @Override
    public Long getUsableCouponId(Long userId, Long couponId) {
        UserCoupon uc = userCouponMapper.selectOne(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getCouponId, couponId)
                .eq(UserCoupon::getStatus, 0));
        return uc != null ? uc.getId() : null;
    }

    @Override
    public List<String> autoReceiveCoupons(Long userId) {
        // 按用户加锁，防止同一用户并发重复领取
        ReentrantLock lock = lockMap.computeIfAbsent(userId, k -> new ReentrantLock());
        lock.lock();
        try {
            return doAutoReceiveCoupons(userId);
        } finally {
            lock.unlock();
            // 清理空闲锁，防止内存泄漏
            if (!lock.hasQueuedThreads()) {
                lockMap.remove(userId);
            }
        }
    }

    private List<String> doAutoReceiveCoupons(Long userId) {
        List<String> newCouponNames = new ArrayList<>();

        // 查出所有启用中、有效期内、有库存的优惠券
        LocalDateTime now = LocalDateTime.now();
        List<Coupon> available = this.list(new LambdaQueryWrapper<Coupon>()
                .eq(Coupon::getStatus, 1)
                .le(Coupon::getStartTime, now)
                .ge(Coupon::getEndTime, now)
                .gt(Coupon::getRemainCount, 0));

        if (available.isEmpty()) return newCouponNames;

        // 查出用户已领取的所有优惠券（含已使用/已过期）
        List<UserCoupon> userCouponList = userCouponMapper.selectList(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId));

        for (Coupon coupon : available) {
            // 统计该用户领取此券的数量（所有状态）
            long userCount = userCouponList.stream()
                    .filter(uc -> uc.getCouponId().equals(coupon.getId()))
                    .count();

            // 计算还可领取的张数
            long canReceive = coupon.getPerLimit() - userCount;
            if (canReceive <= 0) continue;

            // 逐一领取，直到领满上限或库存不足
            for (int i = 0; i < canReceive; i++) {
                // 再次检查库存（防止并发）
                Coupon latest = this.getById(coupon.getId());
                if (latest == null || latest.getRemainCount() <= 0) break;

                UserCoupon userCoupon = new UserCoupon();
                userCoupon.setUserId(userId);
                userCoupon.setCouponId(coupon.getId());
                userCoupon.setStatus(0);
                userCoupon.setCreateTime(now);
                userCouponMapper.insert(userCoupon);

                latest.setRemainCount(latest.getRemainCount() - 1);
                this.updateById(latest);

                newCouponNames.add(coupon.getName());
            }
        }

        return newCouponNames;
    }
}
