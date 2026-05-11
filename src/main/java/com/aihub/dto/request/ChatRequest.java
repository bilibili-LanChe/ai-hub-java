package com.aihub.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChatRequest {

    /** 会话ID，为空时自动创建新会话 */
    private Long conversationId;

    @NotBlank(message = "模型不能为空")
    private String model;

    @NotBlank(message = "消息内容不能为空")
    private String content;

    /** 是否流式返回 */
    private boolean stream = false;
}
