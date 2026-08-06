package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.common.MailService;
import com.itheima.workorder1.config.TenantContext;
import com.itheima.workorder1.dto.*;
import com.itheima.workorder1.entity.Invite;
import com.itheima.workorder1.entity.Tenant;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.InviteRepository;
import com.itheima.workorder1.repository.TenantRepository;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.service.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 企业租户 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final InviteRepository inviteRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Duration INVITE_TTL = Duration.ofDays(7);

    @Override
    @Transactional
    public TenantVO register(RegisterOrgDTO dto) {
        if (userRepository.existsByUsername(dto.getAdminUsername())) {
            throw new RuntimeException("用户名已存在: " + dto.getAdminUsername());
        }
        if (StringUtils.isNotBlank(dto.getAdminEmail())
                && userRepository.existsByEmail(dto.getAdminEmail())) {
            throw new RuntimeException("邮箱已被注册: " + dto.getAdminEmail());
        }

        Tenant tenant = tenantRepository.save(Tenant.builder()
                .code(generateUniqueCode())
                .name(dto.getOrgName())
                .status("ACTIVE")
                .build());

        User admin = userRepository.save(User.builder()
                .username(dto.getAdminUsername())
                .password(passwordEncoder.encode(dto.getAdminPassword()))
                .email(dto.getAdminEmail())
                .role("ADMIN")
                .accountStatus("ENABLED")
                .tenantId(tenant.getId())
                .build());

        log.info("企业注册成功: tenantId={}, code={}, admin={}",
                tenant.getId(), tenant.getCode(), admin.getUsername());
        return TenantVO.fromEntity(tenant);
    }

    @Override
    public TenantVO getCurrentTenantInfo() {
        Tenant tenant = tenantRepository.findById(requireTenantId())
                .orElseThrow(() -> new RuntimeException("企业不存在"));
        return TenantVO.fromEntity(tenant);
    }

    @Override
    @Transactional
    public void updateCurrentTenantInfo(TenantInfoDTO dto) {
        Tenant tenant = tenantRepository.findById(requireTenantId())
                .orElseThrow(() -> new RuntimeException("企业不存在"));
        tenant.setName(dto.getName());
        tenantRepository.save(tenant);
    }

    @Override
    @Transactional
    public InviteVO inviteMember(InviteMemberDTO dto) {
        Long tenantId = requireTenantId();
        String email = dto.getEmail().trim();
        if (inviteRepository.existsByTenantIdAndEmailAndStatus(tenantId, email, "PENDING")) {
            throw new RuntimeException("该邮箱已有待接受的邀请");
        }
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("该邮箱已是系统用户");
        }

        Invite invite = inviteRepository.save(Invite.builder()
                .tenantId(tenantId)
                .email(email)
                .token(UUID.randomUUID().toString().replace("-", ""))
                .role(dto.getRole())
                .status("PENDING")
                .expiresAt(LocalDateTime.now().plus(INVITE_TTL))
                .build());

        // 发送邀请邮件（异步；失败不影响邀请记录创建）
        try {
            mailService.sendHtml(email, "企协 OfficeHub - 加入企业邀请",
                    "<p>您好：</p><p>您已被邀请加入企协 OfficeHub 企业协作平台，请点击链接完成注册加入：</p>"
                            + "<p><a href=\"/#/register?token=" + invite.getToken()
                            + "\">接受邀请并注册</a></p>"
                            + "<p>链接 7 天内有效。</p>");
        } catch (Exception e) {
            log.warn("邀请邮件发送失败: email={}, err={}", email, e.getMessage());
        }

        log.info("邀请成员: tenantId={}, email={}, role={}", tenantId, email, dto.getRole());
        return InviteVO.fromEntity(invite);
    }

    @Override
    public List<InviteVO> listInvites() {
        Long tenantId = requireTenantId();
        return inviteRepository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(InviteVO::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public void revokeInvite(Long inviteId) {
        Long tenantId = requireTenantId();
        Invite invite = inviteRepository.findById(inviteId)
                .orElseThrow(() -> new RuntimeException("邀请不存在"));
        if (!tenantId.equals(invite.getTenantId())) {
            throw new RuntimeException("无权操作该邀请");
        }
        invite.setStatus("EXPIRED");
        inviteRepository.save(invite);
    }

    @Override
    @Transactional
    public void acceptInvite(AcceptInviteDTO dto) {
        Invite invite = inviteRepository.findByToken(dto.getToken())
                .orElseThrow(() -> new RuntimeException("邀请无效或已失效"));
        if (!"PENDING".equals(invite.getStatus())) {
            throw new RuntimeException("邀请已失效");
        }
        if (invite.getExpiresAt().isBefore(LocalDateTime.now())) {
            invite.setStatus("EXPIRED");
            inviteRepository.save(invite);
            throw new RuntimeException("邀请已过期");
        }
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new RuntimeException("用户名已存在: " + dto.getUsername());
        }

        userRepository.save(User.builder()
                .username(dto.getUsername())
                .password(passwordEncoder.encode(dto.getPassword()))
                .email(invite.getEmail())
                .role(invite.getRole())
                .accountStatus("ENABLED")
                .tenantId(invite.getTenantId())
                .build());
        invite.setStatus("ACCEPTED");
        inviteRepository.save(invite);
        log.info("邀请已接受: tenantId={}, username={}, role={}",
                invite.getTenantId(), dto.getUsername(), invite.getRole());
    }

    @Override
    public List<UserVO> listMembers() {
        Long tenantId = requireTenantId();
        return userRepository.findByTenantId(tenantId).stream()
                .filter(u -> !"PLATFORM_ADMIN".equals(u.getRole()))
                .map(UserVO::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public void updateMemberRole(Long userId, String role) {
        User user = requireMemberInTenant(userId, requireTenantId());
        user.setRole(role);
        userRepository.save(user);
        log.info("更新成员角色: userId={}, role={}", userId, role);
    }

    @Override
    @Transactional
    public void toggleMemberStatus(Long userId) {
        User user = requireMemberInTenant(userId, requireTenantId());
        user.setAccountStatus("ENABLED".equals(user.getAccountStatus()) ? "DISABLED" : "ENABLED");
        userRepository.save(user);
        log.info("切换成员状态: userId={}, status={}", userId, user.getAccountStatus());
    }

    // ==================== 私有工具 ====================

    /** 从 TenantContext 取当前租户，非企业成员则报错 */
    private Long requireTenantId() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new RuntimeException("非企业成员，无租户上下文");
        }
        return tenantId;
    }

    /** 校验用户属于指定租户后返回 */
    private User requireMemberInTenant(Long userId, Long tenantId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在: id=" + userId));
        if (!tenantId.equals(user.getTenantId())) {
            throw new RuntimeException("无权操作该成员");
        }
        return user;
    }

    /** 生成唯一企业码（6 位大写字母数字） */
    private String generateUniqueCode() {
        for (int i = 0; i < 10; i++) {
            String code = randomCode(6);
            if (!tenantRepository.existsByCode(code)) {
                return code;
            }
        }
        throw new RuntimeException("企业码生成失败，请重试");
    }

    private String randomCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(CODE_CHARS.charAt(
                    ThreadLocalRandom.current().nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }
}
