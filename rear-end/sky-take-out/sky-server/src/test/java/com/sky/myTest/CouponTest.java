package com.sky.myTest;

import com.sky.service.CouponService;
import com.sky.service.impl.CouponServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.stereotype.Controller;

@SpringBootTest

public class CouponTest {
    @Autowired
    private CouponService couponService;

    @Test
    public void testGetCouponList() {
        couponService.autoReceiveCoupons((long)18);
    }
}
