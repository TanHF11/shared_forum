package com.sharedforum.common;

import com.sharedforum.common.exception.BusinessException;

/**
 * 当前登录用户上下文。
 *
 * <p>骨架阶段使用 ThreadLocal 保存用户ID，后续接入 JWT 拦截器后，
 * 在请求进入时调用 {@link #setUserId(Long)}，请求结束时调用 {@link #clear()}。</p>
 */
public final class UserContext {

    private static final ThreadLocal<Long> USER_ID_HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void setUserId(Long userId) {
        USER_ID_HOLDER.set(userId);
    }

    public static Long getUserId() {
        Long userId = USER_ID_HOLDER.get();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "未登录或登录已失效");
        }
        return userId;
    }

    public static Long getUserIdOrNull() {
        return USER_ID_HOLDER.get();
    }

    public static void clear() {
        USER_ID_HOLDER.remove();
    }
}
