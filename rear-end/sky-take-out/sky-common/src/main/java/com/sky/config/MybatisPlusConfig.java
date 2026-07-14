package com.sky.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置类
 * <p>
 * 配置 MyBatis-Plus 分页插件，设置数据库类型为 MySQL。
 * </p>
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        //mybatis的拦截器容器，可以理解为一个容器，存放各个功能的插件
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        // 添加分页插件，并指定数据库类型（比如 MySQL）
        PaginationInnerInterceptor paginationInterceptor = new PaginationInnerInterceptor(DbType.MYSQL);

        // 可选：设置溢出逻辑，比如请求第10页但总共只有5页时，是返回空还是返回第5页[citation:6]
        paginationInterceptor.setOverflow(false);

        // 添加分页插件,其他插件也可以同理添加
        interceptor.addInnerInterceptor(paginationInterceptor);
        return interceptor;
    }
}