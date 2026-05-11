package com.aihub.controller;

import com.aihub.common.enums.UserContext;
import com.aihub.common.result.Result;
import com.aihub.dto.request.UpdateTitleRequest;
import com.aihub.dto.response.ConversationResponse;
import com.aihub.service.ConversationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

/**
 * 会话管理接口
 * 所有接口需登录（携带 Authorization: Bearer token）
 *
 * userId 由 JwtAuthFilter 解析 token 后写入响应式上下文，
 * 通过 Mono.deferContextual 取出，无需手动从请求中解析。
 */
@RestController
@RequestMapping("/conversations")
@RequiredArgsConstructor
public class ConversationController {
    //空提交

    private final ConversationService conversationService;

    /**
     * 获取当前用户的会话列表（不含消息内容，按更新时间倒序）
     * GET /conversations
     */
    @GetMapping
    public Mono<Result<List<ConversationResponse>>> list() {
        return Mono.deferContextual(ctx -> {
            Long userId = ctx.get(UserContext.USER_ID_KEY);
            return Mono.fromCallable(() -> conversationService.listByUser(userId))
                    .subscribeOn(Schedulers.boundedElastic())
                    .map(Result::success);
        });
    }

    /**
     * 获取会话详情，包含完整消息记录
     * GET /conversations/{id}
     */
    @GetMapping("/{id}")
    public Mono<Result<ConversationResponse>> detail(@PathVariable Long id) {
        return Mono.deferContextual(ctx -> {
            Long userId = ctx.get(UserContext.USER_ID_KEY);
            return Mono.fromCallable(() -> conversationService.getDetail(id, userId))
                    .subscribeOn(Schedulers.boundedElastic())
                    .map(Result::success);
        });
    }

    /**
     * 修改会话标题
     * PUT /conversations/{id}
     * Body: { "title": "新标题" }
     */
    @PutMapping("/{id}")
    public Mono<Result<Void>> updateTitle(@PathVariable Long id,
                                          @Valid @RequestBody UpdateTitleRequest request) {
        return Mono.deferContextual(ctx -> {
            Long userId = ctx.get(UserContext.USER_ID_KEY);
            return Mono.fromRunnable(() -> conversationService.updateTitle(id, userId, request.getTitle()))
                    .subscribeOn(Schedulers.boundedElastic())
                    .thenReturn(Result.<Void>success());
        });
    }

    /**
     * 删除会话及其所有消息
     * DELETE /conversations/{id}
     */
    @DeleteMapping("/{id}")
    public Mono<Result<Void>> delete(@PathVariable Long id) {
        return Mono.deferContextual(ctx -> {
            Long userId = ctx.get(UserContext.USER_ID_KEY);
            return Mono.fromRunnable(() -> conversationService.delete(id, userId))
                    .subscribeOn(Schedulers.boundedElastic())
                    .thenReturn(Result.<Void>success());
        });
    }
}
