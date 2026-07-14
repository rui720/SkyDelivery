package com.sky.util;

import com.sky.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 用户上下文工具类
 * <p>
 * 从当前请求中解析当前登录用户的 ID 和角色信息，
 * 供 Service 层获取操作者身份。
 * </p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserContext {

    private final JwtUtil jwtUtil;

    public Long getCurrentUserId() {
        HttpServletRequest request = getCurrentRequest();
        if (request == null) {
            throw new BusinessException(401, "无法获取请求上下文");
        }

        Long userId = (Long) request.getAttribute("currentUserId");
        if (userId != null) {
            return userId;
        }

        String token = extractToken(request.getHeader("Authorization"));
        if (token == null) {
            throw new BusinessException(401, "未登录");
        }

        if (!jwtUtil.validateToken(token)) {
            throw new BusinessException(401, "登录已过期，请重新登录");
        }

        String type = jwtUtil.getTokenType(token);
        if (!"user".equals(type)) {
            throw new BusinessException(403, "无权访问");
        }

        userId = jwtUtil.getUserId(token);
        if (userId == null) {
            throw new BusinessException(401, "无效的Token");
        }

        return userId;
    }

    public Long getCurrentUserId(String authorizationHeader) {
        HttpServletRequest request = getCurrentRequest();
        if (request != null) {
            Long userId = (Long) request.getAttribute("currentUserId");
            String tokenType = (String) request.getAttribute("currentTokenType");
            if (userId != null && "user".equals(tokenType)) {
                return userId;
            }
        }

        String token = extractToken(authorizationHeader);
        if (token == null) {
            throw new BusinessException(401, "未登录");
        }

        if (!jwtUtil.validateToken(token)) {
            throw new BusinessException(401, "登录已过期，请重新登录");
        }

        String type = jwtUtil.getTokenType(token);
        if (!"user".equals(type)) {
            throw new BusinessException(403, "无权访问");
        }

        Long userId = jwtUtil.getUserId(token);
        if (userId == null) {
            throw new BusinessException(401, "无效的Token");
        }

        return userId;
    }

    public Long getRiderId() {
        HttpServletRequest request = getCurrentRequest();
        if (request == null) {
            throw new BusinessException(401, "无法获取请求上下文");
        }

        Long riderId = (Long) request.getAttribute("currentUserId");
        String tokenType = (String) request.getAttribute("currentTokenType");
        if (riderId != null && "rider".equals(tokenType)) {
            return riderId;
        }

        throw new BusinessException(403, "无权访问骑手端接口");
    }

    private String extractToken(String token) {
        if (token == null) return null;
        if (token.startsWith("Bearer ")) {
            return token.substring(7);
        }
        return token;
    }

    private HttpServletRequest getCurrentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }
}
