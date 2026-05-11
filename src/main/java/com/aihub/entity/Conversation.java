package com.aihub.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 对话会话实体
 * 一个会话包含多条消息，对应数据库 conversation 表
 */
@Data
@TableName("conversation")
public class Conversation {

    /** 会话ID，自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属用户ID */
    private Long userId;

    /** 会话标题（默认取首条消息前 20 字） */
    private String title;

    /** 该会话使用的模型名称，如 gpt-4o、deepseek-chat */
    private String model;

    /** 创建时间，由 MetaObjectHandler 自动填充 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（有新消息时更新），由 MetaObjectHandler 自动填充 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
