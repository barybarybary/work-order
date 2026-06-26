package com.itheima.workorder1.config;

import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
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
 * 认证过滤器：优先 Session → Token Header → X-User-Id Header
 */
@Slf4j
public class AuthenticationFilter extends OncePerRequestFilter {

    private final RedisTemplate<String, Object> redisTemplate;
    private final UserRepository userRepository;

    private static final String TOKEN_PREFIX = "token:";
    private static final String SESSION_USER_ID = "userId";

    public AuthenticationFilter(RedisTemplate<String, Object> redisTemplate,
                                UserRepository userRepository) {
        this.redisTemplate = redisTemplate;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Long userId = null;

        // 1. Session
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SESSION_USER_ID) != null) {
            userId = (Long) session.getAttribute(SESSION_USER_ID);
            log.debug("认证来源: Session, userId={}", userId);
        }

        // 2. Bearer Token (Redis)
        if (userId == null) {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                Object cached = redisTemplate.opsForValue().get(TOKEN_PREFIX + token);
                if (cached != null) {
                    userId = cached instanceof Integer
                            ? ((Integer) cached).longValue()
                            : (Long) cached;
                    log.debug("认证来源: Bearer Token, userId={}", userId);
                }
            }
        }

        // 3. X-User-Id Header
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

        if (userId != null) {
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                // 禁用用户不允许通过认证
                if (!"ENABLED".equals(user.getAccountStatus())) {
                    log.debug("用户已禁用，拒绝认证: userId={}", userId);
                    chain.doFilter(request, response);
                    return;
                }
                String role = "ROLE_" + user.getRole();
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(
                                userId, null,
                                Collections.singletonList(new SimpleGrantedAuthority(role)));
                SecurityContextHolder.getContext().setAuthentication(auth);
                log.debug("认证完成: userId={}, role={}", userId, role);
            }
        }

        chain.doFilter(request, response);
    }
}
