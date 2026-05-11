package com.aihub.controller;

import com.aihub.common.result.Result;
import com.aihub.dto.request.LoginRequest;
import com.aihub.dto.request.RegisterRequest;
import com.aihub.dto.response.LoginResponse;
import com.aihub.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * 认证接口
 * 注册和登录不需要携带 token，已加入 JwtAuthFilter 白名单
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /**
     * 用户注册
     * POST /auth/register
     * Body: { "username": "xxx", "password": "xxx", "email": "xxx" }
     */
    @PostMapping("/register")
    public Mono<Result<Void>> register(@Valid @RequestBody RegisterRequest request) {
        // UserService 是阻塞调用，切到 boundedElastic 线程池执行
        return Mono.fromRunnable(() -> userService.register(request))
                .subscribeOn(Schedulers.boundedElastic())
                .thenReturn(Result.success());
    }

    /**
     * 用户登录
     * POST /auth/login
     * Body: { "username": "xxx", "password": "xxx" }
     * 返回: { "userId": 1, "username": "xxx", "token": "Bearer xxx" }
     */
    @PostMapping("/login")
    public Mono<Result<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        return Mono.fromCallable(() -> userService.login(request))
                .subscribeOn(Schedulers.boundedElastic())
                .map(Result::success);
    }
}
