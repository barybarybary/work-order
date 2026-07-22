package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.dto.*;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.service.AuthService;
import com.itheima.workorder1.service.OperationLogService;
import com.itheima.workorder1.util.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 认证服务实现 — JWT + 验证码 + 登录限流
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RedisTemplate<String, Object> redisTemplate;
    private final OperationLogService operationLogService;

    private static final String REFRESH_PREFIX = "refresh:";
    private static final String CAPTCHA_PREFIX = "captcha:";
    private static final String LOGIN_FAIL_PREFIX = "loginFail:";
    private static final String BLACKLIST_PREFIX = "bl:";

    private static final Duration REFRESH_TTL = Duration.ofDays(30);
    private static final Duration CAPTCHA_TTL = Duration.ofMinutes(5);
    private static final Duration LOGIN_FAIL_TTL = Duration.ofMinutes(15);

    private static final int MAX_LOGIN_FAILS = 5;
    private static final String CAPTCHA_CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";

    @Override
    public LoginResult login(LoginDTO dto) {
        // 1. 校验验证码
        String captchaKey = CAPTCHA_PREFIX + dto.getCaptchaKey();
        Object cachedCode = redisTemplate.opsForValue().get(captchaKey);
        if (cachedCode == null) {
            throw new RuntimeException("验证码已过期，请刷新后重试");
        }
        if (!dto.getCaptchaCode().equalsIgnoreCase(String.valueOf(cachedCode))) {
            throw new RuntimeException("验证码错误");
        }
        redisTemplate.delete(captchaKey); // 一次性使用

        String account = dto.getAccount();
        log.info("登录请求: account={}", account);

        // 2. 检查登录失败次数
        String failKey = LOGIN_FAIL_PREFIX + account;
        Object failCountObj = redisTemplate.opsForValue().get(failKey);
        int failCount = failCountObj instanceof Integer
                ? (Integer) failCountObj
                : (failCountObj instanceof Long ? ((Long) failCountObj).intValue() : 0);
        if (failCount >= MAX_LOGIN_FAILS) {
            log.warn("登录失败次数过多，账号已锁定: account={}", account);
            throw new RuntimeException("登录失败次数过多，请15分钟后重试");
        }

        // 3. 查找用户
        User user = userRepository.findByUsername(account)
                .or(() -> userRepository.findByEmail(account))
                .orElseThrow(() -> {
                    incrementFailCount(failKey);
                    log.warn("登录失败-账号不存在: account={}", account);
                    return new RuntimeException("用户名或密码错误");
                });

        // 4. 检查账号状态
        if (!"ENABLED".equals(user.getAccountStatus())) {
            log.warn("登录失败-账号已禁用: username={}", user.getUsername());
            throw new RuntimeException("账号已被禁用，请联系管理员");
        }

        // 5. 校验密码
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            incrementFailCount(failKey);
            log.warn("登录失败-密码错误: username={}", user.getUsername());
            throw new RuntimeException("用户名或密码错误");
        }

        // 6. 登录成功 — 清除失败计数
        redisTemplate.delete(failKey);

        // 7. 生成 JWT + RefreshToken
        String token = jwtUtil.generateToken(user.getId(), user.getRole());
        String refreshToken = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(REFRESH_PREFIX + refreshToken, user.getId(), REFRESH_TTL);

        operationLogService.log(user.getId(), user.getUsername(), "USER_LOGIN", "SYSTEM", null, "用户登录");
        log.info("登录成功: username={}, userId={}", user.getUsername(), user.getId());
        return new LoginResult(token, refreshToken, UserVO.fromEntity(user));
    }

    @Override
    public void logout(String token) {
        // 将 access token 加入黑名单（有效期 = JWT 剩余有效时间）
        try {
            Claims claims = jwtUtil.parseToken(token);
            long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (remaining > 0) {
                redisTemplate.opsForValue().set(
                        BLACKLIST_PREFIX + token, "1", Duration.ofMillis(remaining));
            }
        } catch (Exception e) {
            log.debug("登出时解析 token 失败（可能已过期）: {}", e.getMessage());
        }
        log.info("用户已登出，token 已加入黑名单");
    }

    @Override
    public LoginResult refresh(String refreshToken) {
        String key = REFRESH_PREFIX + refreshToken;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached == null) {
            throw new RuntimeException("refreshToken 已过期或无效，请重新登录");
        }
        Long userId = cached instanceof Integer
                ? ((Integer) cached).longValue()
                : (Long) cached;

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        if (!"ENABLED".equals(user.getAccountStatus())) {
            redisTemplate.delete(key);
            throw new RuntimeException("账号已被禁用");
        }

        // 删除旧的 refreshToken，生成新的（Rotation 防重放）
        redisTemplate.delete(key);
        String newRefreshToken = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(REFRESH_PREFIX + newRefreshToken, userId, REFRESH_TTL);

        String newToken = jwtUtil.generateToken(userId, user.getRole());
        log.info("Token 刷新成功: userId={}", userId);
        return new LoginResult(newToken, newRefreshToken, UserVO.fromEntity(user));
    }

    @Override
    public UserVO validate(String token) {
        Long userId = jwtUtil.getUserId(token);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        if (!"ENABLED".equals(user.getAccountStatus())) {
            throw new RuntimeException("账号已被禁用");
        }
        return UserVO.fromEntity(user);
    }

    @Override
    public CaptchaVO generateCaptcha() {
        String captchaKey = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String code = generateRandomCode(4);

        redisTemplate.opsForValue().set(CAPTCHA_PREFIX + captchaKey, code, CAPTCHA_TTL);

        String base64Image = generateCaptchaImage(code);
        return new CaptchaVO(captchaKey, base64Image);
    }

    @Override
    public Long getUserIdByToken(String token) {
        try {
            // 检查黑名单
            if (Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + token))) {
                return null;
            }
            return jwtUtil.getUserId(token);
        } catch (Exception e) {
            return null;
        }
    }

    /** 判断 token 是否在黑名单中（供 Filter 使用） */
    public boolean isBlacklisted(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + token));
    }

    // ==================== 私有方法 ====================

    private void incrementFailCount(String failKey) {
        redisTemplate.opsForValue().increment(failKey);
        redisTemplate.expire(failKey, LOGIN_FAIL_TTL);
    }

    private String generateRandomCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int idx = ThreadLocalRandom.current().nextInt(CAPTCHA_CHARS.length());
            sb.append(CAPTCHA_CHARS.charAt(idx));
        }
        return sb.toString();
    }

    private String generateCaptchaImage(String code) {
        int width = 120, height = 44;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();

        // 背景
        g.setColor(new Color(245, 247, 250));
        g.fillRect(0, 0, width, height);

        // 干扰线
        g.setColor(new Color(200, 210, 220));
        for (int i = 0; i < 5; i++) {
            int x1 = ThreadLocalRandom.current().nextInt(width);
            int y1 = ThreadLocalRandom.current().nextInt(height);
            int x2 = ThreadLocalRandom.current().nextInt(width);
            int y2 = ThreadLocalRandom.current().nextInt(height);
            g.drawLine(x1, y1, x2, y2);
        }

        // 文字
        g.setFont(new Font("Arial", Font.BOLD, 24));
        for (int i = 0; i < code.length(); i++) {
            g.setColor(new Color(
                    ThreadLocalRandom.current().nextInt(80),
                    ThreadLocalRandom.current().nextInt(120),
                    ThreadLocalRandom.current().nextInt(180)));
            int x = 18 + i * 22 + ThreadLocalRandom.current().nextInt(6);
            int y = 30 + ThreadLocalRandom.current().nextInt(8);
            g.drawString(String.valueOf(code.charAt(i)), x, y);
        }

        g.dispose();

        try (ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "PNG", bos);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bos.toByteArray());
        } catch (Exception e) {
            log.error("生成验证码图片失败", e);
            throw new RuntimeException("验证码生成失败");
        }
    }
}
