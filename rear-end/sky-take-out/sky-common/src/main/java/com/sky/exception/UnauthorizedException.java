package com.sky.exception;

/**
 * 未授权异常类
 * <p>
 * 表示用户未登录或 Token 无效/过期，由 {@code GlobalExceptionHandler} 统一处理返回 401。
 * </p>
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
