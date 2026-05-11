package com.aihub.common.enums;

import reactor.util.context.Context;

/**
 * 在 WebFlux 响应式上下文中传递当前用户 ID
 */
public class UserContext {
    public static final String USER_ID_KEY = "userId";

    public static Context of(Long userId) {
        return Context.of(USER_ID_KEY, userId);
    }
}
