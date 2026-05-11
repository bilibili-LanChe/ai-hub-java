package com.aihub.service.impl;

import com.aihub.client.AiServiceClient;
import com.aihub.common.exception.BusinessException;
import com.aihub.common.result.ResultCode;
import com.aihub.dto.request.ChatRequest;
import com.aihub.dto.response.ConversationResponse;
import com.aihub.dto.response.MessageResponse;
import com.aihub.entity.Conversation;
import com.aihub.entity.Message;
import com.aihub.mapper.ConversationMapper;
import com.aihub.mapper.MessageMapper;
import com.aihub.service.ChatService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 对话核心服务
 *
 * 普通对话流程：准备会话 → 查历史 → 调 Python 服务 → 保存消息 → 返回结果
 * 流式对话流程：准备会话 → 保存用户消息 → 查历史 → 调 Python SSE → 边推边收 → 结束后保存 AI 消息
 *
 * MyBatis-Plus 是阻塞 IO，所有 DB 操作需切到 boundedElastic 线程池执行，
 * 避免阻塞 WebFlux 的 Reactor 事件循环线程。
 */
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final AiServiceClient aiServiceClient;
    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;

    /**
     * 普通对话（非流式）
     * 等待 AI 完整回复后一次性返回
     */
    @Override
    public Mono<ConversationResponse> chat(ChatRequest request, Long userId) {
        // DB 操作切到阻塞线程池
        return Mono.fromCallable(() -> prepareConversation(request, userId))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(conversation -> {
                    // 构建含历史记录的消息列表，发送给 Python 服务实现多轮对话
                    List<Map<String, String>> messages = buildMessages(conversation.getId(), request.getContent());
                    Map<String, Object> body = new HashMap<>();
                    body.put("model", request.getModel());
                    body.put("messages", messages);
                    body.put("stream", false);

                    return aiServiceClient.chatCompletion(body)
                            .flatMap(resp -> Mono.fromCallable(() -> saveAndBuildResponse(resp, conversation, request.getModel(), request.getContent()))
                                    .subscribeOn(Schedulers.boundedElastic()));
                });
    }

    /**
     * 流式对话（SSE）
     * 实时推送 AI 生成的每个 token，全部结束后将完整内容落库
     */
    @Override
    public Flux<String> chatStream(ChatRequest request, Long userId) {
        return Mono.fromCallable(() -> prepareConversation(request, userId))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(conversation -> {
                    // 流式模式：先保存用户消息（fire-and-forget，不阻塞主流程）
                    Mono.fromCallable(() -> saveMessage(conversation.getId(), "user", request.getContent(), null))
                            .subscribeOn(Schedulers.boundedElastic()).subscribe();

                    List<Map<String, String>> messages = buildMessages(conversation.getId(), request.getContent());
                    Map<String, Object> body = new HashMap<>();
                    body.put("model", request.getModel());
                    body.put("messages", messages);
                    body.put("stream", true);

                    // 用 StringBuilder 拼接流式输出的完整内容，供最终落库使用
                    StringBuilder fullContent = new StringBuilder();
                    return aiServiceClient.chatCompletionStream(body)
                            .doOnNext(chunk -> {
                                // 跳过结束标记，只处理有内容的数据帧
                                if (!chunk.equals("data: [DONE]")) {
                                    // SSE 格式：去掉 "data: " 前缀取 JSON payload
                                    String payload = chunk.startsWith("data: ") ? chunk.substring(6) : chunk;
                                    try {
                                        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                                        Map<?, ?> map = mapper.readValue(payload, Map.class);
                                        Object content = map.get("content");
                                        if (content != null) fullContent.append(content);
                                    } catch (Exception ignored) {
                                        // 非 JSON 行（如空行）直接跳过
                                    }
                                }
                            })
                            // 流结束后将 AI 完整回复异步落库（记录模型名便于前端分组）
                            .doOnComplete(() ->
                                    Mono.fromCallable(() -> saveMessage(conversation.getId(), "assistant", fullContent.toString(), request.getModel()))
                                            .subscribeOn(Schedulers.boundedElastic()).subscribe()
                            );
                });
    }

    // ── 私有方法 ────────────────────────────────────────────────────────────

    /**
     * 获取或创建会话
     * - 传了 conversationId：校验归属后直接使用已有会话（多轮对话续接）
     * - 未传 conversationId：自动创建新会话，标题取首条消息前 20 字
     */
    private Conversation prepareConversation(ChatRequest request, Long userId) {
        if (request.getConversationId() != null) {
            Conversation c = conversationMapper.selectById(request.getConversationId());
            if (c == null || !c.getUserId().equals(userId)) {
                throw new BusinessException(ResultCode.NOT_FOUND);
            }
            return c;
        }
        // 新建会话
        Conversation c = new Conversation();
        c.setUserId(userId);
        c.setModel(request.getModel());
        // 自动截取首条消息作为会话标题
        c.setTitle(request.getContent().length() > 20
                ? request.getContent().substring(0, 20) + "..."
                : request.getContent());
        conversationMapper.insert(c);
        return c;
    }

    /**
     * 构建发送给模型的消息列表（多轮对话上下文）
     * 从数据库读取该会话的历史消息，再追加当前用户消息
     */
    private List<Map<String, String>> buildMessages(Long conversationId, String userContent) {
        List<Message> history = messageMapper.selectList(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversationId)
                        .orderByAsc(Message::getId)
        );
        // 历史消息转为模型所需的 {"role":..., "content":...} 格式
        List<Map<String, String>> messages = history.stream().map(m -> {
            Map<String, String> msg = new HashMap<>();
            msg.put("role", m.getRole());
            msg.put("content", m.getContent());
            return msg;
        }).collect(Collectors.toCollection(ArrayList::new));

        // 追加本次用户消息
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userContent);
        messages.add(userMsg);
        return messages;
    }

    /**
     * 持久化一条消息到数据库
     * @param model assistant 消息传模型名；user 消息传 null
     */
    private Message saveMessage(Long conversationId, String role, String content, String model) {
        Message msg = new Message();
        msg.setConversationId(conversationId);
        msg.setRole(role);
        msg.setContent(content);
        msg.setModel(model);
        msg.setTokens(0);
        messageMapper.insert(msg);
        return msg;
    }

    /**
     * 非流式专用：解析 Python 服务响应，保存用户消息和 AI 消息，构建返回 DTO
     */
    @SuppressWarnings("unchecked")
    private ConversationResponse saveAndBuildResponse(Map<?, ?> resp, Conversation conversation, String model, String userContent) {
        // 保存用户消息
        saveMessage(conversation.getId(), "user", userContent, null);

        // 从 choices[0].message.content 中取出 AI 回复文本
        List<Map<?, ?>> choices = (List<Map<?, ?>>) resp.get("choices");
        String aiContent = "";
        if (choices != null && !choices.isEmpty()) {
            Map<?, ?> message = (Map<?, ?>) choices.get(0).get("message");
            if (message != null) aiContent = (String) message.get("content");
        }

        // 保存 AI 回复消息（记录模型名）
        saveMessage(conversation.getId(), "assistant", aiContent, model);

        // 构建并返回响应 DTO（只返回本次 AI 消息，历史消息由 /conversations/{id} 接口查询）
        ConversationResponse response = new ConversationResponse();
        response.setId(conversation.getId());
        response.setTitle(conversation.getTitle());
        response.setModel(conversation.getModel());
        response.setCreatedAt(conversation.getCreatedAt());

        MessageResponse aiMsg = new MessageResponse();
        aiMsg.setRole("assistant");
        aiMsg.setContent(aiContent);
        response.setMessages(List.of(aiMsg));
        return response;
    }
}
