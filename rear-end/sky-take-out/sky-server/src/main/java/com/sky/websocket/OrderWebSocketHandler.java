package com.sky.websocket;

import com.sky.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 订单推送处理器
 * <p>
 * 管理 WebSocket 连接，为管理员/骑手建立长连接通道，
 * 在新订单通知、订单状态变更时向客户端推送实时消息。
 * </p>
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class OrderWebSocketHandler extends TextWebSocketHandler {

    private static final Map<String, WebSocketSession> adminSessions = new ConcurrentHashMap<>();
    private static final Map<Long, WebSocketSession> userSessionMap = new ConcurrentHashMap<>();
    private static final Map<Long, WebSocketSession> riderSessionMap = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JwtUtil jwtUtil;

    /**
     * 建立连接后
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String channel = getChannel(session);
        String token = getParam(session, "token");

        switch (channel) {
            case "user" -> {
                Long userId = parseUserIdFromToken(token);
                if (userId != null) {
                    userSessionMap.put(userId, session);
                    log.info("用户WebSocket连接建立: userId={}, sessionId={}", userId, session.getId());
                } else {
                    log.warn("用户WebSocket连接缺少有效token: {}", session.getId());
                }
            }
            case "rider" -> {
                Long riderId = parseUserIdFromToken(token);
                if (riderId != null) {
                    riderSessionMap.put(riderId, session);
                    log.info("骑手WebSocket连接建立: riderId={}, sessionId={}", riderId, session.getId());
                } else {
                    log.warn("骑手WebSocket连接缺少有效token: {}", session.getId());
                }
            }
            default -> {
                adminSessions.put(session.getId(), session);
                log.info("管理端WebSocket连接建立: sessionId={}, 当前连接数: {}", session.getId(), adminSessions.size());
            }
        }
    }

    private Long parseUserIdFromToken(String token) {
        if (token == null || token.isEmpty()) return null;
        try {
            if (!jwtUtil.validateToken(token)) return null;
            return jwtUtil.getUserId(token);
        } catch (Exception e) {
            log.warn("解析token失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     *  关闭连接后
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String channel = getChannel(session);
        switch (channel) {
            case "user" -> {
                Long userId = findUserIdBySession(session);
                if (userId != null) userSessionMap.remove(userId);
            }
            case "rider" -> {
                Long riderId = findRiderIdBySession(session);
                if (riderId != null) riderSessionMap.remove(riderId);
            }
            default -> adminSessions.remove(session.getId());
        }
        log.info("WebSocket连接关闭: {}, channel: {}", session.getId(), channel);
    }

    /**
     * 处理消息
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        log.debug("收到WebSocket消息: {}", message.getPayload());
    }

    /**
     * 处理错误
     */
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket传输错误: {}", session.getId(), exception);
        if (session.isOpen()) {
            session.close();
        }
        String channel = getChannel(session);
        switch (channel) {
            case "user" -> {
                Long userId = findUserIdBySession(session);
                if (userId != null) userSessionMap.remove(userId);
            }
            case "rider" -> {
                Long riderId = findRiderIdBySession(session);
                if (riderId != null) riderSessionMap.remove(riderId);
            }
            default -> adminSessions.remove(session.getId());
        }
    }

    private String getChannel(WebSocketSession session) {
        URI uri = session.getUri();
        if (uri == null) return "admin";
        String path = uri.getPath();
        String query = uri.getQuery();

        if (path != null && path.contains("/ws/rider")) return "rider";

        if (query != null) {
            if (query.contains("channel=user")) return "user";
            if (query.contains("channel=rider")) return "rider";
        }
        return "admin";
    }

    private String getParam(WebSocketSession session, String key) {
        URI uri = session.getUri();
        if (uri == null) return null;
        String query = uri.getQuery();
        if (query == null) return null;
        for (String param : query.split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && kv[0].equals(key)) {
                return kv[1];
            }
        }
        return null;
    }

    private Long findUserIdBySession(WebSocketSession session) {
        for (Map.Entry<Long, WebSocketSession> entry : userSessionMap.entrySet()) {
            if (entry.getValue().equals(session)) return entry.getKey();
        }
        return null;
    }

    private Long findRiderIdBySession(WebSocketSession session) {
        for (Map.Entry<Long, WebSocketSession> entry : riderSessionMap.entrySet()) {
            if (entry.getValue().equals(session)) return entry.getKey();
        }
        return null;
    }

    // ==================== 消息推送方法 ====================

    /**
     * 新订单通知 → 管理端
     */
    public void sendNewOrderNotification(Map<String, Object> orderInfo) {
        broadcastToAdmin(Map.of(
                "type", "NEW_ORDER",
                "data", orderInfo,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 新订单通知 → 骑手端（可接单）
     */
    public void sendNewOrderToRider(Map<String, Object> orderInfo) {
        broadcastToRider(Map.of(
                "type", "NEW_ORDER_AVAILABLE",
                "data", orderInfo,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 订单状态变更 → 管理端 + 对应用户端
     */
    public void sendOrderStatusChange(Long userId, Map<String, Object> statusInfo) {
        broadcastToAdmin(Map.of(
                "type", "ORDER_STATUS_CHANGE",
                "data", statusInfo,
                "timestamp", System.currentTimeMillis()
        ));

        if (userId != null) {
            sendToUser(userId, Map.of(
                    "type", "ORDER_STATUS_CHANGE",
                    "data", statusInfo,
                    "timestamp", System.currentTimeMillis()
            ));
        }
    }

    /**
     * 订单状态变更 → 骑手端
     */
    public void sendOrderStatusToRider(Map<String, Object> statusInfo) {
        broadcastToRider(Map.of(
                "type", "ORDER_STATUS_CHANGE",
                "data", statusInfo,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 骑手接单通知 → 管理端 + 用户端
     */
    public void sendRiderAccepted(Long userId, Map<String, Object> info) {
        broadcastToAdmin(Map.of(
                "type", "RIDER_ACCEPTED",
                "data", info,
                "timestamp", System.currentTimeMillis()
        ));

        if (userId != null) {
            sendToUser(userId, Map.of(
                    "type", "RIDER_ACCEPTED",
                    "data", info,
                    "timestamp", System.currentTimeMillis()
            ));
        }
    }

    /**
     * 骑手送达通知 → 管理端 + 用户端
     */
    public void sendRiderCompleted(Long userId, Map<String, Object> info) {
        broadcastToAdmin(Map.of(
                "type", "RIDER_COMPLETED",
                "data", info,
                "timestamp", System.currentTimeMillis()
        ));

        if (userId != null) {
            sendToUser(userId, Map.of(
                    "type", "RIDER_COMPLETED",
                    "data", info,
                    "timestamp", System.currentTimeMillis()
            ));
        }
    }

    /**
     * 骑手位置更新 → 用户端 + 管理端
     */
    public void sendRiderLocationUpdate(Long riderId, Double lng, Double lat) {
        Map<String, Object> locationData = Map.of(
                "riderId", riderId, "lng", lng, "lat", lat
        );

        for (Map.Entry<Long, WebSocketSession> entry : userSessionMap.entrySet()) {
            sendToSession(entry.getValue(), Map.of(
                    "type", "RIDER_LOCATION",
                    "data", locationData,
                    "timestamp", System.currentTimeMillis()
            ));
        }

        broadcastToAdmin(Map.of(
                "type", "RIDER_LOCATION",
                "data", locationData,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 店铺状态变更 → 用户端 + 骑手端
     */
    public void sendShopStatusChange(Integer status) {
        Map<String, Object> data = Map.of("status", status);

        broadcastToUser(Map.of(
                "type", "SHOP_STATUS_CHANGE",
                "data", data,
                "timestamp", System.currentTimeMillis()
        ));

        broadcastToRider(Map.of(
                "type", "SHOP_STATUS_CHANGE",
                "data", data,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 通知公告变更 → 用户端 + 骑手端
     */
    public void sendNoticeChange(String action, Map<String, Object> noticeInfo) {
        Map<String, Object> data = Map.of("action", action, "notice", noticeInfo);

        broadcastToUser(Map.of(
                "type", "NOTICE_CHANGE",
                "data", data,
                "timestamp", System.currentTimeMillis()
        ));

        broadcastToRider(Map.of(
                "type", "NOTICE_CHANGE",
                "data", data,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 订单取消通知 → 管理端 + 骑手端
     */
    public void sendOrderCancelNotification(Map<String, Object> orderInfo) {
        broadcastToAdmin(Map.of(
                "type", "ORDER_CANCELLED",
                "data", orderInfo,
                "timestamp", System.currentTimeMillis()
        ));
        broadcastToRider(Map.of(
                "type", "ORDER_CANCELLED",
                "data", orderInfo,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 退款取货请求 → 骑手端（骑手上门取货）
     */
    public void sendRefundPickupRequest(Map<String, Object> orderInfo) {
        broadcastToRider(Map.of(
                "type", "REFUND_PICKUP_REQUEST",
                "data", orderInfo,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 退款取货状态变更 → 管理端 + 用户端
     */
    public void sendRefundPickupStatusChange(Long userId, Map<String, Object> statusInfo) {
        broadcastToAdmin(Map.of(
                "type", "REFUND_PICKUP_STATUS",
                "data", statusInfo,
                "timestamp", System.currentTimeMillis()
        ));

        if (userId != null) {
            sendToUser(userId, Map.of(
                    "type", "REFUND_PICKUP_STATUS",
                    "data", statusInfo,
                    "timestamp", System.currentTimeMillis()
            ));
        }

        // 如果有骑手ID，通知对应的骑手
        Object riderIdObj = statusInfo.get("riderId");
        if (riderIdObj instanceof Number) {
            sendToRider(((Number) riderIdObj).longValue(), Map.of(
                    "type", "REFUND_PICKUP_STATUS",
                    "data", statusInfo,
                    "timestamp", System.currentTimeMillis()
            ));
        }
    }

    // ==================== 发送给指定用户/骑手 ====================

    public void sendToUser(Long userId, Map<String, Object> message) {
        WebSocketSession session = userSessionMap.get(userId);
        if (session != null && session.isOpen()) {
            sendToSession(session, message);
        }
    }

    public void sendToRider(Long riderId, Map<String, Object> message) {
        WebSocketSession session = riderSessionMap.get(riderId);
        if (session != null && session.isOpen()) {
            sendToSession(session, message);
        }
    }

    // ==================== 广播 ====================

    private void broadcastToAdmin(Map<String, Object> message) {
        broadcast(adminSessions, message);
    }

    private void broadcastToUser(Map<String, Object> message) {
        for (WebSocketSession session : userSessionMap.values()) {
            sendToSession(session, message);
        }
    }

    private void broadcastToRider(Map<String, Object> message) {
        for (WebSocketSession session : riderSessionMap.values()) {
            sendToSession(session, message);
        }
    }

    private void broadcast(Map<String, WebSocketSession> sessions, Map<String, Object> message) {
        for (WebSocketSession session : sessions.values()) {
            sendToSession(session, message);
        }
    }

    private void sendToSession(WebSocketSession session, Map<String, Object> message) {
        if (session == null || !session.isOpen()) return;
        try {
            String json = objectMapper.writeValueAsString(message);
            session.sendMessage(new TextMessage(json));
        } catch (IOException e) {
            log.error("发送WebSocket消息失败: {}", session.getId(), e);
        }
    }
}