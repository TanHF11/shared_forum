package com.sharedforum.common;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 统一响应体：{@code code + message + data}。
 *
 * <p>成功时 {@code code = 200}；失败时由全局异常处理器转换成对应业务码。</p>
 *
 * @param <T> 业务数据类型
 */
@Schema(description = "统一响应体")
public class Result<T> {

    @Schema(description = "业务码", example = "200")
    private int code;

    @Schema(description = "提示信息", example = "success")
    private String message;

    @Schema(description = "业务数据，无返回值时为 null")
    private T data;

    public Result() {
    }

    public Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 成功并返回数据。
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), data);
    }

    /**
     * 成功但无返回数据。
     */
    public static <T> Result<T> success() {
        return success(null);
    }

    /**
     * 成功并自定义提示信息。
     */
    public static <T> Result<T> success(String message, T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), message, data);
    }

    /**
     * 失败，使用业务码枚举中的默认提示信息。
     */
    public static <T> Result<T> failure(ResultCode resultCode) {
        return failure(resultCode.getCode(), resultCode.getMessage());
    }

    /**
     * 失败，自定义提示信息。
     */
    public static <T> Result<T> failure(ResultCode resultCode, String message) {
        return failure(resultCode.getCode(), message);
    }

    /**
     * 失败，完全自定义业务码与提示信息。
     */
    public static <T> Result<T> failure(int code, String message) {
        return new Result<>(code, message, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
