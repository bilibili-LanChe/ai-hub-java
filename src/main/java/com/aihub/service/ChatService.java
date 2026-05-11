package com.aihub.service;

import com.aihub.dto.request.ChatRequest;
import com.aihub.dto.response.ConversationResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ChatService {
    Mono<ConversationResponse> chat(ChatRequest request, Long userId);
    Flux<String> chatStream(ChatRequest request, Long userId);
}
