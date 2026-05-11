package com.aihub.service;

import com.aihub.dto.response.ConversationResponse;

import java.util.List;

public interface ConversationService {
    List<ConversationResponse> listByUser(Long userId);
    ConversationResponse getDetail(Long conversationId, Long userId);
    void delete(Long conversationId, Long userId);
}
