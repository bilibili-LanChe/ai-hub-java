package com.aihub.controller;

import com.aihub.common.enums.UserContext;
import com.aihub.common.result.Result;
import com.aihub.dto.response.UserProfileResponse;
import com.aihub.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * 用户接口
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 获取当前登录用户的基本信息
     * GET /user/profile
     * 返回: { "userId": 1, "username": "xxx", "email": "xxx" }
     * 用于侧边栏底部展示用户名和邮箱
     */
    @GetMapping("/profile")
    public Mono<Result<UserProfileResponse>> profile() {
        return Mono.deferContextual(ctx -> {
            Long userId = ctx.get(UserContext.USER_ID_KEY);
            return Mono.fromCallable(() -> userService.getProfile(userId))
                    .subscribeOn(Schedulers.boundedElastic())
                    .map(Result::success);
        });
    }
}
