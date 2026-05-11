package com.aihub.controller;

import com.aihub.common.enums.UserContext;
import com.aihub.common.result.Result;
import com.aihub.dto.request.ChatRequest;
import com.aihub.dto.response.ConversationResponse;
import com.aihub.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * 对话接口
 * 提供普通对话和流式对话两种模式
 *
 * 普通模式：等 AI 生成完毕后一次性返回，适合简短问答
 * 流式模式：实时推送每个 token，适合长文本生成，前端用 SSE 接收
 */
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    /**
     * 普通对话（非流式）
     * POST /chat
     * Body: { "model": "deepseek-chat", "content": "你好", "conversationId": null }
     * conversationId 为空时自动创建新会话，非空时续接已有会话
     */
    @PostMapping
    public Mono<Result<ConversationResponse>> chat(@Valid @RequestBody ChatRequest request) {
        return Mono.deferContextual(ctx -> {
            Long userId = ctx.get(UserContext.USER_ID_KEY);
            return chatService.chat(request, userId).map(Result::success);
        });
    }

    /**
     * 流式对话（SSE）
     * POST /chat/stream
     * 返回 Content-Type: text/event-stream，每帧格式：data: {"content":"..."}
     * 前端使用 EventSource 或 fetch + ReadableStream 接收
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@Valid @RequestBody ChatRequest request) {
        return Mono.deferContextual(ctx -> {
            Long userId = ctx.get(UserContext.USER_ID_KEY);
            return Mono.just(chatService.chatStream(request, userId));
        }).flatMapMany(f -> f);
    }
}
