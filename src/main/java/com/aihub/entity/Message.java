package com.aihub.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息实体
 * 记录会话中每一条用户或 AI 的消息，对应数据库 message 表
 */
@Data
@TableName("message")
public class Message {

    /** 消息ID，自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属会话ID */
    private Long conversationId;

    /** 消息角色：user（用户）/ assistant（AI）/ system（系统提示词） */
    private String role;

    /** 消息正文内容 */
    private String content;

    /** 生成该条消息使用的模型（assistant 消息记录，user 消息为 null） */
    private String model;

    /** 本条消息消耗的 token 数，暂存 0，后续可接入计费 */
    private Integer tokens;

    /** 创建时间，由 MetaObjectHandler 自动填充 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
