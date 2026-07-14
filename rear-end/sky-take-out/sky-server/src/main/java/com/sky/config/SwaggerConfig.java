package com.sky.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 *接口文档配置类
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("苍穹外卖 API")//文档标题
                        .description("苍穹外卖管理系统接口文档")//文档描述
                        .version("1.0.0"))//版本
                .schemaRequirement("Authorization", new SecurityScheme()//创建一个名为Authorization的安全认证方案
                        .type(SecurityScheme.Type.HTTP)//设置HTTP认证类型
                        .scheme("bearer")//	设置 HTTP 认证方案
                        .bearerFormat("JWT")//	说明 Token 的格式
                        .in(SecurityScheme.In.HEADER)//	设置 Token 放在请求的哪个位置
                        .name("Authorization"))//设置请求头的名称
                .addSecurityItem(new SecurityRequirement().addList("Authorization"));//应用认证方案
    }
}
