package com.sky.config;

import com.sky.websocket.OrderWebSocketHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket配置类
 * 信息通知事实推送
 * 配置域名和触发WebSocket的url
 */
@Configuration
@EnableWebSocket
public class WebSocketConfiguration implements WebSocketConfigurer {

    private final OrderWebSocketHandler orderWebSocketHandler;

    @Value("${sky.websocket.allowed-origins:*}")
    private String allowedOrigins;//允许哪些来源的网页发起 WebSocket 连接

    public WebSocketConfiguration(OrderWebSocketHandler orderWebSocketHandler) {
        this.orderWebSocketHandler = orderWebSocketHandler;//因为该属性黑丝final类型，所以通过构造器注入
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {//注册 WebSocket 处理器
        if ("*".equals(allowedOrigins)) {
            registry.addHandler(orderWebSocketHandler, "/ws/order", "/ws/rider")//指明能够触发socket的路径ur
                    .setAllowedOriginPatterns("*");//允许所有域名
        } else {
            registry.addHandler(orderWebSocketHandler, "/ws/order", "/ws/rider")
                    .setAllowedOrigins(allowedOrigins.split(","));//通过,分割，拆开后依次添加域名
        }
    }
}