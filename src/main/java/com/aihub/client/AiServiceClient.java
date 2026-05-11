package com.aihub.client;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Python AI 服务 HTTP 客户端
 *
 * 封装对 ai-hub Python 服务的所有调用，屏蔽 HTTP 细节。
 * WebClient 实例由 WebClientConfig 注入，已预置 base_url 和 X-Internal-Key。
 */
@Component
@RequiredArgsConstructor
public class AiServiceClient {

    private final WebClient aiServiceWebClient;

    /**
     * 普通对话（非流式）
     * 请求体字段：model、messages、stream=false
     *
     * @return Python 服务原始响应 Map（含 choices、usage 等字段）
     */
    public Mono<Map> chatCompletion(Map<String, Object> requestBody) {
        return aiServiceWebClient.post()
                .uri("/v1/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class);
    }

    /**
     * 流式对话（SSE）
     * 请求体字段：model、messages、stream=true
     * 每个 chunk 格式为 "data: {\"content\":\"...\"}"，最后一条为 "data: [DONE]"
     *
     * @return 字符串流，由 ChatController 直接透传给前端
     */
    public Flux<String> chatCompletionStream(Map<String, Object> requestBody) {
        return aiServiceWebClient.post()
                .uri("/v1/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToFlux(String.class);
    }

    /**
     * 图像生成
     * 请求体字段：model、prompt、n、size、quality、response_format
     *
     * @return Python 服务原始响应 Map（含 created、data 列表）
     */
    public Mono<Map> imageGeneration(Map<String, Object> requestBody) {
        return aiServiceWebClient.post()
                .uri("/v1/images/generations")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class);
    }
}
