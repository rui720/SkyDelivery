package com.sky.config;

import com.sky.interceptor.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * JWT拦截器配置类，使用的是Spring MVC框架拦截的
 */
@Configuration
@RequiredArgsConstructor//Lombok 注解，为 final 字段生成构造方法
public class WebConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")//设置拦截器要拦截哪些路径
                .excludePathPatterns(//放行的接口
                        "/api/auth/login",
                        "/api/auth/logout",
                        "/api/rider/login",
                        "/api/rider/sms/send-code",
                        "/api/user/wx/login",
                        "/api/user/phone/login",
                        "/api/user/sms/send-code",
                        "/api/admin/sms/send-code",
                        "/api/payment/alipay/notify",
                        "/api/payment/alipay/return"
                );
    }
}
