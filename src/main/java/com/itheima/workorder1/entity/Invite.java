package com.itheima.workorder1.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 成员邀请
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "invite")
public class Invite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 目标租户ID */
    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    /** 被邀请人邮箱 */
    @Column(nullable = false, length = 100)
    private String email;

    /** 邀请令牌 */
    @Column(nullable = false, unique = true, length = 64)
    private String token;

    /** 授予角色 */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String role = "USER";

    /** 状态: PENDING-待接受, ACCEPTED-已接受, EXPIRED-已过期 */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING";

    /** 过期时间 */
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    /** 创建时间 */
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
