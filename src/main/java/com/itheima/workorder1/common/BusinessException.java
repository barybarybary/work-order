package com.itheima.workorder1.common;

import lombok.Getter;

/**
 * 业务异常
 * 用于 Service 层抛出可预见的业务规则违反，由 GlobalExceptionHandler 统一处理
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        super(message);
        this.code = 400;
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    /** 资源不存在 */
    public static BusinessException notFound(String message) {
        return new BusinessException(404, message);
    }

    /** 无权操作 */
    public static BusinessException forbidden(String message) {
        return new BusinessException(403, message);
    }

    /** 参数错误 */
    public static BusinessException badRequest(String message) {
        return new BusinessException(400, message);
    }
}
