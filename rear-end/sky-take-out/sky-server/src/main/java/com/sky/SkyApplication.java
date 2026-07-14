package com.sky;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 苍穹外卖应用主启动类
 * <p>
 * 启动 Spring Boot 应用，开启定时任务、缓存注解支持。
 * </p>
 */
@SpringBootApplication
@EnableScheduling
@EnableCaching
@Slf4j
public class SkyApplication {
	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(SkyApplication.class, args);

		try {
			context.getBean(org.apache.ibatis.session.SqlSessionFactory.class);
			log.info("SqlSessionFactory 创建成功");
		} catch (Exception e) {
			log.warn("SqlSessionFactory 创建失败: {}", e.getMessage());
		}

		try {
			context.getBean(com.sky.mapper.EmployeeMapper.class);
			log.info("EmployeeMapper 注入成功");
		} catch (Exception e) {
			log.warn("EmployeeMapper 注入失败: {}", e.getMessage());
		}
	}
}
