package com.sky.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 跨域资源共享配置类
 * 允许前端（不同域名）访问后端 API
 */
@Configuration
public class CorsConfig {

    @Value("${sky.cors.allowed-origins:*}")
    private String allowedOrigins; //跨域允许的来源地址

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        //通过if判断，动态选择是允许所有来源还是只允许某些来源
        if ("*".equals(allowedOrigins)) {
            config.addAllowedOriginPattern("*");
        } else {
            //不同域名，通过","分割，拆开后依次通过config.addAllowedOrigin添加
            for (String origin : allowedOrigins.split(",")) {
                config.addAllowedOrigin(origin.trim());
            }
        }

        config.addAllowedHeader("*");//不限制请求头
        config.addAllowedMethod("*");//不限制请求方法
        config.setAllowCredentials(!"*".equals(allowedOrigins));//若其里面为真，则允许携带cookie
        config.setMaxAge(3600L);//缓存时间

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}