package com.sky.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sky.tool.Result;
import com.sky.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 拦截器
 * <p>
 * Spring MVC 拦截器，对请求进行 JWT Token 校验和解析，
 * 根据 tokenType 区分 admin/user/rider 角色，
 * 将用户 ID 和角色注入请求属性中供后续使用。
 * </p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            sendError(response, 401, "未登录，请先登录");
            return false;
        }

        String token = authHeader.substring(7);
        if (!jwtUtil.validateToken(token)) {
            sendError(response, 401, "Token无效或已过期，请重新登录");
            return false;
        }

        Long userId = jwtUtil.getUserId(token);
        String username = jwtUtil.getUsername(token);
        String name = jwtUtil.getName(token);
        String tokenType = jwtUtil.getTokenType(token);
        Integer role = jwtUtil.getRole(token);

        request.setAttribute("currentUserId", userId);
        request.setAttribute("currentUsername", username);
        request.setAttribute("currentName", name);
        request.setAttribute("currentRole", role);
        request.setAttribute("currentToken", token);
        request.setAttribute("currentTokenType", tokenType);

        String uri = request.getRequestURI();

        if (uri.startsWith("/api/employee")
                || uri.startsWith("/api/dish")
                || uri.startsWith("/api/setmeal")
                || uri.startsWith("/api/category")
                || uri.startsWith("/api/order")
                || uri.startsWith("/api/workspace")
                || uri.startsWith("/api/statistics")
                || uri.startsWith("/api/admin")) {
            if (tokenType == null) {
                sendError(response, 401, "Token版本过旧，请重新登录");
                return false;
            }
            if (!"admin".equals(tokenType)) {
                sendError(response, 403, "无权访问管理端接口");
                return false;
            }
        }

        if (uri.startsWith("/api/rider")) {
            if (tokenType == null) {
                sendError(response, 401, "Token版本过旧，请重新登录");
                return false;
            }
            if (!"rider".equals(tokenType)) {
                sendError(response, 403, "无权访问骑手端接口");
                return false;
            }
        }

        if (uri.startsWith("/api/user")) {
            if (tokenType == null) {
                sendError(response, 401, "Token版本过旧，请重新登录");
                return false;
            }
            if (!"user".equals(tokenType)) {
                sendError(response, 403, "无权访问用户端接口");
                return false;
            }
        }

        return true;
    }

    private void sendError(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        Result<String> result = Result.error(code, message);
        ObjectMapper mapper = new ObjectMapper();
        response.getWriter().write(mapper.writeValueAsString(result));
    }
}
