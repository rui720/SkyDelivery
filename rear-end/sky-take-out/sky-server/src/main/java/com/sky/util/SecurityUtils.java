package com.sky.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 安全工具类
 * <p>
 * 提供静态方法获取当前请求中的用户 ID 和角色信息，
 * 判断当前用户是否为超级管理员等权限校验功能。
 * </p>
 */
public class SecurityUtils {

    public static Long getCurrentUserId() {
        HttpServletRequest request = getRequest();
        if (request == null) return null;
        Object userId = request.getAttribute("currentUserId");
        if (userId instanceof Long) {
            return (Long) userId;
        }
        if (userId instanceof Integer) {
            return ((Integer) userId).longValue();
        }
        return null;
    }

    public static String getCurrentUsername() {
        HttpServletRequest request = getRequest();
        return request != null ? (String) request.getAttribute("currentUsername") : null;
    }

    public static String getCurrentName() {
        HttpServletRequest request = getRequest();
        return request != null ? (String) request.getAttribute("currentName") : null;
    }

    public static Integer getCurrentRole() {
        HttpServletRequest request = getRequest();
        return request != null ? (Integer) request.getAttribute("currentRole") : null;
    }

    public static boolean isSuperAdmin() {
        Integer role = getCurrentRole();
        return role != null && role == 0;
    }

    /**
     * 判断当前用户是否可以管理指定角色的目标用户
     * <p>
     * 权限规则：
     * <ul>
     *   <li>role=0 超级管理员：可管理所有员工</li>
     *   <li>role=1 普通管理员：仅可管理 role=2 普通员工</li>
     *   <li>role=2 普通员工：不可管理任何员工</li>
     * </ul>
     *
     * @param targetRole 目标员工的角色
     * @return true 表示有权管理
     */
    public static boolean canManage(Integer targetRole) {
        Integer currentRole = getCurrentRole();
        if (currentRole == null) return false;
        // role=0 超管可管理所有人
        if (currentRole == 0) return true;
        // role=1 管理员仅可管理 role=2 普通员工
        if (currentRole == 1) return targetRole != null && targetRole == 2;
        // role=2 普通员工不可管理任何人
        return false;
    }

    private static HttpServletRequest getRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getRequest() : null;
    }
}
