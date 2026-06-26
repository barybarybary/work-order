package com.itheima.workorder1.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一响应结果封装
 *
 * @param <T> 数据类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> {

    /** 状态码 */
    private Integer code;
    /** 消息 */
    private String message;
    /** 数据 */
    private T data;

    // ==================== 成功响应 ====================

    public static <T> Result<T> ok() {
        return new Result<>(200, "操作成功", null);
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "操作成功", data);
    }

    public static <T> Result<T> ok(String message, T data) {
        return new Result<>(200, message, data);
    }

    /** 仅返回消息，不携带数据（解决泛型推断冲突） */
    public static <T> Result<T> okMsg(String message) {
        return new Result<>(200, message, null);
    }

    // ==================== 失败响应 ====================

    public static <T> Result<T> error(String message) {
        return new Result<>(500, message, null);
    }

    public static <T> Result<T> error(Integer code, String message) {
        return new Result<>(code, message, null);
    }

    // ==================== 常用状态 ====================

    public static <T> Result<T> badRequest(String message) {
        return new Result<>(400, message, null);
    }

    public static <T> Result<T> unauthorized(String message) {
        return new Result<>(401, message == null ? "未登录或登录已过期" : message, null);
    }

    public static <T> Result<T> forbidden(String message) {
        return new Result<>(403, message == null ? "无权限访问" : message, null);
    }

    public static <T> Result<T> notFound(String message) {
        return new Result<>(404, message == null ? "资源不存在" : message, null);
    }
}
