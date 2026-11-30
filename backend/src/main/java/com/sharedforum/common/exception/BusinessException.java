package com.sharedforum.common.exception;

import com.sharedforum.common.ResultCode;

/**
 * 业务异常。由全局异常处理器统一转换成 Result 响应。
 *
 * <p>示例：{@code throw new BusinessException(ResultCode.CONFLICT, "学号已注册");}</p>
 */
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        this(ResultCode.BAD_REQUEST.getCode(), message);
    }

    public BusinessException(ResultCode resultCode) {
        this(resultCode.getCode(), resultCode.getMessage());
    }

    public BusinessException(ResultCode resultCode, String message) {
        this(resultCode.getCode(), message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
