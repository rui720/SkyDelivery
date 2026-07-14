package com.sky.exception;

import lombok.Getter;

/**
 * 业务异常类
 * <p>
 * 自定义运行时异常，携带错误码和错误信息，由 {@code GlobalExceptionHandler} 统一处理。
 * </p>
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        super(message);
        this.code = 500;
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}
