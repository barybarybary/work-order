package com.itheima.workorder1.config;

import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Optional;

/**
 * 认证过滤器（JWT 无状态认证）
 * 流程：Bearer Token → 黑名单检查 → JWT 解析 → Redis fallback → X-User-Id Header
 */
@Slf4j
public class AuthenticationFilter extends OncePerRequestFilter {

    private final RedisTemplate<String, Object> redisTemplate;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    private static final String TOKEN_PREFIX = "token:";
    private static final String BLACKLIST_PREFIX = "bl:";

    public AuthenticationFilter(RedisTemplate<String, Object> redisTemplate,
                                UserRepository userRepository,
                                JwtUtil jwtUtil) {
        this.redisTemplate = redisTemplate;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Long userId = null;

        // 1. Bearer Token — 优先 JWT 自解析，失败则 Redis 查找（UUID token）
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            // 检查黑名单（登出撤销的 token）
            if (Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + token))) {
                log.debug("Token 已被撤销（黑名单中）");
            } else {
                // 先尝试 JWT 解析
                try {
                    userId = jwtUtil.getUserId(token);
                    log.debug("认证来源: JWT Bearer Token, userId={}", userId);
                } catch (Exception e) {
                    // JWT 解析失败，尝试 Redis 查找（旧版 UUID token 兼容）
                    Object cached = redisTemplate.opsForValue().get(TOKEN_PREFIX + token);
                    if (cached != null) {
                        userId = cached instanceof Integer
                                ? ((Integer) cached).longValue()
                                : (Long) cached;
                        log.debug("认证来源: Redis Bearer Token, userId={}", userId);
                    } else {
                        log.debug("Token 无效: JWT 解析失败且 Redis 中未找到");
                    }
                }
            }
        }

        // 2. X-User-Id Header（内部调用 fallback）
        if (userId == null) {
            String userIdHeader = request.getHeader("X-User-Id");
            if (userIdHeader != null) {
                try {
                    userId = Long.valueOf(userIdHeader);
                    log.debug("认证来源: X-User-Id Header, userId={}", userId);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        boolean authenticated = false;
        try {
            if (userId != null) {
                Optional<User> userOpt = userRepository.findById(userId);
                if (userOpt.isPresent()) {
                    User user = userOpt.get();
                    if ("ENABLED".equals(user.getAccountStatus())) {
                        // 注入租户上下文：数据库用户为唯一权威来源
                        TenantContext.setTenantId(user.getTenantId());
                        String role = "ROLE_" + user.getRole();
                        UsernamePasswordAuthenticationToken auth =
                                new UsernamePasswordAuthenticationToken(
                                        userId, null,
                                        Collections.singletonList(new SimpleGrantedAuthority(role)));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                        authenticated = true;
                        log.debug("认证完成: userId={}, role={}, tenantId={}",
                                userId, role, user.getTenantId());
                    } else {
                        log.debug("用户已禁用，拒绝认证: userId={}", userId);
                    }
                }
            }
            chain.doFilter(request, response);
        } finally {
            // 无论成功失败，清理线程租户上下文，防止线程池串号
            TenantContext.clear();
            if (authenticated) {
                SecurityContextHolder.clearContext();
            }
        }
    }
}
