package com.aihub.service.impl;

import com.aihub.common.exception.BusinessException;
import com.aihub.common.result.ResultCode;
import com.aihub.dto.response.ConversationResponse;
import com.aihub.dto.response.MessageResponse;
import com.aihub.entity.Conversation;
import com.aihub.entity.Message;
import com.aihub.mapper.ConversationMapper;
import com.aihub.mapper.MessageMapper;
import com.aihub.service.ConversationService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;

    /**
     * 查询当前用户的所有会话，按最后更新时间倒序（最新的排前面）
     */
    @Override
    public List<ConversationResponse> listByUser(Long userId) {
        List<Conversation> list = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getUserId, userId)
                        .orderByDesc(Conversation::getUpdatedAt)
        );
        return list.stream().map(this::toResponse).toList();
    }

    /**
     * 获取会话详情，同时加载该会话下的所有消息（按时间正序）
     * 若会话不存在或不属于当前用户，抛出 NOT_FOUND
     */
    @Override
    public ConversationResponse getDetail(Long conversationId, Long userId) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        // 校验会话存在且属于当前用户，防止越权访问
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        ConversationResponse response = toResponse(conversation);
        // 加载消息列表，按 ID 升序还原对话顺序
        List<Message> messages = messageMapper.selectList(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversationId)
                        .orderByAsc(Message::getId)
        );
        response.setMessages(messages.stream().map(this::toMessageResponse).toList());
        return response;
    }

    /**
     * 删除会话及其下所有消息（先删消息，再删会话，避免孤儿数据）
     * 同样校验归属，防止越权删除
     */
    @Override
    public void delete(Long conversationId, Long userId) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        // 先删除该会话下的所有消息
        messageMapper.delete(
                new LambdaQueryWrapper<Message>().eq(Message::getConversationId, conversationId)
        );
        // 再删除会话本身
        conversationMapper.deleteById(conversationId);
    }

    /**
     * 修改会话标题
     */
    @Override
    public void updateTitle(Long conversationId, Long userId, String title) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        conversation.setTitle(title);
        conversationMapper.updateById(conversation);
    }

    /** Conversation 实体 → ConversationResponse DTO（不含消息列表） */
    private ConversationResponse toResponse(Conversation c) {
        ConversationResponse r = new ConversationResponse();
        r.setId(c.getId());
        r.setTitle(c.getTitle());
        r.setModel(c.getModel());
        r.setCreatedAt(c.getCreatedAt());
        r.setUpdatedAt(c.getUpdatedAt());
        return r;
    }

    /** Message 实体 → MessageResponse DTO */
    private MessageResponse toMessageResponse(Message m) {
        MessageResponse r = new MessageResponse();
        r.setId(m.getId());
        r.setRole(m.getRole());
        r.setContent(m.getContent());
        r.setModel(m.getModel());
        r.setCreatedAt(m.getCreatedAt());
        return r;
    }
}
