package com.aihub.config;

import com.aihub.common.enums.UserContext;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * JWT 鉴权过滤器（WebFlux 全局 WebFilter）
 *
 * 请求流程：
 *   1. 白名单路径直接放行（注册/登录）
 *   2. 其他路径读取 Authorization: Bearer <token>
 *   3. 解析 token 拿到 userId，写入响应式上下文（contextWrite）
 *   4. 下游 Controller 通过 Mono.deferContextual 取出 userId
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter implements WebFilter {

    private final JwtConfig jwtConfig;

    /** 不需要鉴权的路径前缀 */
    private static final List<String> WHITE_LIST = List.of(
            "/auth/register",
            "/auth/login",
            "/actuator/health"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        // 白名单直接放行
        if (WHITE_LIST.stream().anyMatch(path::startsWith)) {
            return chain.filter(exchange);
        }

        // 取 Authorization header
        String header = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        try {
            // 截掉 "Bearer " 前缀，解析 token 拿到 userId
            String token = header.substring(7);
            Long userId = jwtConfig.getUserId(token);
            // 将 userId 写入响应式上下文，供后续链路使用
            return chain.filter(exchange)
                    .contextWrite(UserContext.of(userId));
        } catch (JwtException e) {
            // token 无效或过期
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }
}
