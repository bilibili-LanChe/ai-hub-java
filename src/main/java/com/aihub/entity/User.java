package com.aihub.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体
 * 对应数据库 user 表
 */
@Data
@TableName("user")
public class User {

    /** 用户ID，自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录用户名，唯一 */
    private String username;

    /** 密码（BCrypt 加密后存储，禁止存明文） */
    private String password;

    /** 邮箱，可选 */
    private String email;

    /** 账号状态：1 正常  0 禁用 */
    private Integer status;

    /** 创建时间，由 MetaObjectHandler 自动填充 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间，由 MetaObjectHandler 自动填充 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
