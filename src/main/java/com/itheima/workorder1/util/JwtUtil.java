package com.itheima.workorder1.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类 — 自包含 Token，不再依赖 Redis 查 userId
 */
@Component
public class JwtUtil {

    private final SecretKey key;

    public JwtUtil(@Value("${jwt.secret:work-order-1-jwt-secret-key-2024-minimum-256-bit!!}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** 生成 Access Token（12 小时有效），tenantId 为 null（平台管理员）时存空串 */
    public String generateToken(Long userId, String role, Long tenantId) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + 12 * 3600 * 1000L);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .claim("tenantId", tenantId == null ? "" : String.valueOf(tenantId))
                .issuedAt(now)
                .expiration(exp)
                .signWith(key)
                .compact();
    }

    /** 解析 Token，返回 Claims */
    public Claims parseToken(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** 从 Token 提取 userId */
    public Long getUserId(String token) {
        return Long.valueOf(parseToken(token).getSubject());
    }

    /** 从 Token 提取角色 */
    public String getRole(String token) {
        return parseToken(token).get("role", String.class);
    }

    /** 从 Token 提取租户ID（无租户返回 null） */
    public Long getTenantId(String token) {
        String v = parseToken(token).get("tenantId", String.class);
        return (v == null || v.isBlank()) ? null : Long.valueOf(v);
    }

    /** 校验 Token 是否有效（不抛异常即有效） */
    public boolean isValid(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }
}
