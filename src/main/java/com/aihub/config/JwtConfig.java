package com.aihub.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类
 * 负责 token 的生成、解析、用户ID提取
 * secret 和过期时间从 application.yml 读取
 */
@Component
public class JwtConfig {

    /** 签名密钥，至少 32 位字符 */
    @Value("${jwt.secret}")
    private String secret;

    /** token 有效期，单位毫秒（默认 86400000 = 24 小时） */
    @Value("${jwt.expire}")
    private long expire;

    /** 将配置的字符串密钥转换为 HMAC-SHA 密钥对象 */
    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 JWT token
     * @param userId   用户ID，写入 subject
     * @param username 用户名，写入自定义 claim
     */
    public String generateToken(Long userId, String username) {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expire))
                .signWith(getKey())
                .compact();
    }

    /**
     * 解析 token，返回 Claims（包含所有 payload 字段）
     * token 无效或过期时抛出 JwtException
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从 token 中直接提取用户ID
     */
    public Long getUserId(String token) {
        return Long.valueOf(parseToken(token).getSubject());
    }
}
