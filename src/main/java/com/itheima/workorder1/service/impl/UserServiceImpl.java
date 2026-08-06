package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.common.MailService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.*;
import com.itheima.workorder1.entity.Tenant;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.TenantRepository;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.service.OperationLogService;
import com.itheima.workorder1.service.UserService;
import com.itheima.workorder1.util.JwtUtil;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 用户 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final OperationLogService operationLogService;
    private final JwtUtil jwtUtil;

    private static final String TOKEN_PREFIX = "token:";
    private static final String BLACKLIST_PREFIX = "bl:";
    private static final String CAPTCHA_PREFIX = "captcha:";
    private static final Duration TOKEN_TTL = Duration.ofHours(24);
    private static final Duration CAPTCHA_TTL = Duration.ofMinutes(5);
    private static final String CAPTCHA_CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";

    @Override
    @Transactional
    public void createUser(CreateUserDTO dto) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new RuntimeException("用户名已存在: " + dto.getUsername());
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("邮箱已被注册: " + dto.getEmail());
        }

        User user = User.builder()
                .username(dto.getUsername())
                .password(passwordEncoder.encode(dto.getPassword()))
                .email(dto.getEmail())
                .department(dto.getDepartment())
                .role(dto.getRole() != null ? dto.getRole() : "USER")
                .accountStatus("ENABLED")
                .build();

        user = userRepository.save(user);
        operationLogService.log(user.getId(), user.getUsername(), "CREATE_USER", "USER", user.getId(), "管理员创建用户: username=" + dto.getUsername() + ", role=" + user.getRole());
        log.info("管理员创建用户成功: username={}, role={}", user.getUsername(), user.getRole());
        mailService.sendAccountCreated(dto.getEmail(), dto.getUsername(), dto.getPassword());
    }

    @Override
    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        operationLogService.log(userId, user.getUsername(), "CHANGE_PASSWORD", "SYSTEM", null, "用户自助修改密码");
        log.info("密码修改成功: userId={}", userId);
    }

    @Override
    @Transactional
    public void resetPassword(Long userId, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        operationLogService.log(userId, user.getUsername(), "RESET_PASSWORD", "USER", userId, "管理员重置密码");
        log.info("管理员重置密码: userId={}", userId);
    }

    @Override
    public LoginResult login(LoginDTO dto) {
        String account = dto.getAccount();
        log.info("登录请求: account={}", account);

        // 验证码校验
        String captchaKey = dto.getCaptchaKey();
        String captchaCode = dto.getCaptchaCode();
        if (captchaKey != null && !captchaKey.isBlank()) {
            if (captchaCode == null || captchaCode.isBlank()) {
                throw new RuntimeException("请输入验证码");
            }
            String redisKey = CAPTCHA_PREFIX + captchaKey;
            Object stored = redisTemplate.opsForValue().get(redisKey);
            if (stored == null) {
                throw new RuntimeException("验证码已过期，请刷新后重试");
            }
            if (!stored.toString().equalsIgnoreCase(captchaCode.trim())) {
                throw new RuntimeException("验证码错误");
            }
            // 验证码一次性使用，校验后删除
            redisTemplate.delete(redisKey);
        }

        User user = userRepository.findByUsername(account)
                .or(() -> userRepository.findByEmail(account))
                .orElseThrow(() -> {
                    log.warn("登录失败-账号不存在: account={}", account);
                    return new RuntimeException("用户名或密码错误");
                });

        // 企业码校验：填了企业码则必须匹配用户所属租户
        if (StringUtils.isNotBlank(dto.getTenantCode())) {
            Tenant tenant = tenantRepository.findByCode(dto.getTenantCode())
                    .orElseThrow(() -> new RuntimeException("企业不存在: " + dto.getTenantCode()));
            if (!tenant.getId().equals(user.getTenantId())) {
                log.warn("登录失败-账号不属于该企业: username={}, tenantCode={}",
                        user.getUsername(), dto.getTenantCode());
                throw new RuntimeException("该账号不属于该企业");
            }
        }

        log.info("查找到用户: id={}, username={}, status={}",
                user.getId(), user.getUsername(), user.getAccountStatus());

        if (!"ENABLED".equals(user.getAccountStatus())) {
            log.warn("登录失败-账号已禁用: username={}", user.getUsername());
            throw new RuntimeException("账号已被禁用，请联系管理员");
        }

        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            log.warn("登录失败-密码错误: username={}", user.getUsername());
            throw new RuntimeException("用户名或密码错误");
        }

        // 企业停用校验：停用企业的成员不允许登录
        if (user.getTenantId() != null) {
            Tenant tenant = tenantRepository.findById(user.getTenantId())
                    .orElseThrow(() -> new RuntimeException("企业不存在"));
            if (!"ACTIVE".equals(tenant.getStatus())) {
                log.warn("登录失败-企业已停用: username={}, tenantId={}",
                        user.getUsername(), user.getTenantId());
                throw new RuntimeException("企业已停用，请联系平台管理员");
            }
        }

        // 生成 JWT Token（自包含，不依赖 Redis）并存入 Redis 作为 fallback
        String token = jwtUtil.generateToken(user.getId(), user.getRole(), user.getTenantId());
        redisTemplate.opsForValue().set(TOKEN_PREFIX + token, user.getId(), TOKEN_TTL);

        operationLogService.log(user.getId(), user.getUsername(), "USER_LOGIN", "SYSTEM", null, "用户登录");
        log.info("登录成功: username={}", user.getUsername());
        return new LoginResult(token, null, UserVO.fromEntity(user));
    }

    @Override
    public Long getUserIdByToken(String token) {
        Object cached = redisTemplate.opsForValue().get(TOKEN_PREFIX + token);
        if (cached == null) return null;
        return cached instanceof Integer
                ? ((Integer) cached).longValue()
                : (Long) cached;
    }

    @Override
    public UserVO findById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在: id=" + userId));
        return UserVO.fromEntity(user);
    }

    @Override
    public UserVO findByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在: " + username));
        return UserVO.fromEntity(user);
    }

    @Override
    public void removeToken(String token) {
        // 删除旧版 Redis key
        redisTemplate.delete(TOKEN_PREFIX + token);
        // JWT 黑名单：将 token 加入黑名单，有效期 = JWT 剩余有效时间
        try {
            io.jsonwebtoken.Claims claims = jwtUtil.parseToken(token);
            long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (remaining > 0) {
                redisTemplate.opsForValue().set(
                        BLACKLIST_PREFIX + token, "1", Duration.ofMillis(remaining));
            }
        } catch (Exception e) {
            log.debug("登出时解析 token 失败（可能已过期）: {}", e.getMessage());
        }
        log.info("Token 已删除并加入黑名单");
    }

    // ==================== 管理员用户管理 ====================

    @Override
    public PageResult<UserVO> listUsers(int page, int size,
                                         String keyword, String role, String status) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 关键字搜索：匹配用户名或邮箱
            if (StringUtils.isNotBlank(keyword)) {
                String pattern = "%" + keyword + "%";
                Predicate p1 = cb.like(root.get("username"), pattern);
                Predicate p2 = cb.like(root.get("email"), pattern);
                predicates.add(cb.or(p1, p2));
            }

            // 角色筛选
            if (StringUtils.isNotBlank(role)) {
                predicates.add(cb.equal(root.get("role"), role));
            }

            // 状态筛选
            if (StringUtils.isNotBlank(status)) {
                predicates.add(cb.equal(root.get("accountStatus"), status));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<User> userPage = userRepository.findAll(spec, pageable);
        Page<UserVO> voPage = userPage.map(UserVO::fromEntity);

        return PageResult.of(voPage);
    }

    @Override
    @Transactional
    public void updateUser(Long userId, UpdateUserDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在: id=" + userId));

        // 检查邮箱是否被其他用户占用
        if (userRepository.existsByEmailAndIdNot(dto.getEmail(), userId)) {
            throw new RuntimeException("邮箱已被其他用户使用: " + dto.getEmail());
        }

        user.setEmail(dto.getEmail());
        user.setDepartment(dto.getDepartment());
        user.setRole(dto.getRole());
        user.setAccountStatus(dto.getAccountStatus());
        userRepository.save(user);

        operationLogService.log(userId, user.getUsername(), "UPDATE_USER", "USER", userId, "管理员编辑用户");
        log.info("管理员编辑用户成功: userId={}", userId);
    }

    @Override
    @Transactional
    public void deleteUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new RuntimeException("用户不存在: id=" + userId);
        }
        String username = userRepository.findById(userId).map(User::getUsername).orElse(null);
        userRepository.deleteById(userId);
        operationLogService.log(null, username, "DELETE_USER", "USER", userId, "管理员删除用户: " + (username != null ? username : userId));
        log.info("管理员删除用户: userId={}", userId);
    }

    @Override
    @Transactional
    public void toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在: id=" + userId));

        String newStatus = "ENABLED".equals(user.getAccountStatus())
                ? "DISABLED" : "ENABLED";
        user.setAccountStatus(newStatus);
        userRepository.save(user);

        operationLogService.log(userId, user.getUsername(), "TOGGLE_USER", "USER", userId, "切换用户状态: " + newStatus);
        log.info("管理员切换用户状态: userId={}, newStatus={}", userId, newStatus);
    }

    // ==================== 用户自助操作 ====================

    @Override
    @Transactional
    public UserVO updateProfile(Long userId, UpdateProfileDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (dto.getEmail() != null) {
            if (userRepository.existsByEmailAndIdNot(dto.getEmail(), userId)) {
                throw new RuntimeException("邮箱已被其他用户使用: " + dto.getEmail());
            }
            user.setEmail(dto.getEmail());
        }
        if (dto.getPhone() != null) {
            user.setPhone(dto.getPhone());
        }
        if (dto.getAvatar() != null) {
            user.setAvatar(dto.getAvatar());
        }
        if (dto.getDepartment() != null) {
            user.setDepartment(dto.getDepartment());
        }

        user = userRepository.save(user);
        log.info("用户更新个人信息: userId={}", userId);
        return UserVO.fromEntity(user);
    }

    @Override
    public List<UserVO> findEngineers() {
        return userRepository.findAll().stream()
                .filter(u -> "ENGINEER".equals(u.getRole()) && "ENABLED".equals(u.getAccountStatus()))
                .map(UserVO::fromEntity)
                .toList();
    }

    @Override
    public CaptchaVO generateCaptcha() {
        String captchaKey = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String code = generateRandomCode(4);
        redisTemplate.opsForValue().set(CAPTCHA_PREFIX + captchaKey, code, CAPTCHA_TTL);
        String base64Image = generateCaptchaImage(code);
        return new CaptchaVO(captchaKey, base64Image);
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
        g.setColor(new Color(245, 247, 250));
        g.fillRect(0, 0, width, height);
        g.setColor(new Color(200, 210, 220));
        for (int i = 0; i < 5; i++) {
            int x1 = ThreadLocalRandom.current().nextInt(width);
            int y1 = ThreadLocalRandom.current().nextInt(height);
            int x2 = ThreadLocalRandom.current().nextInt(width);
            int y2 = ThreadLocalRandom.current().nextInt(height);
            g.drawLine(x1, y1, x2, y2);
        }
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
