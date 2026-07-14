package com.sky.aspect;

import com.sky.annotation.RequireSuperAdmin;
import com.sky.exception.BusinessException;
import com.sky.util.SecurityUtils;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

/**
 * 超级管理员权限校验切面
 * <p>
 * 通过 AOP 拦截 {@link com.sky.annotation.RequireSuperAdmin} 注解，
 * 在执行标注方法前校验当前用户是否为超级管理员。
 * </p>
 */
@Aspect
@Component
public class SuperAdminAspect {

    @Before("@annotation(requireSuperAdmin)")
    public void checkSuperAdmin(RequireSuperAdmin requireSuperAdmin) {
        if (!SecurityUtils.isSuperAdmin()) {
            throw new BusinessException(403, "仅超级管理员可执行此操作");
        }
    }
}
