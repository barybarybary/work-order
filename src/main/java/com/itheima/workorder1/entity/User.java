package com.itheima.workorder1.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 用户实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user")
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = Long.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class User {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 用户名（唯一） */
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    /** 密码（加密存储） */
    @Column(nullable = false, length = 200)
    private String password;

    /** 邮箱 */
    @Column(length = 100)
    private String email;

    /** 手机号 */
    @Column(length = 20)
    private String phone;

    /** 头像URL */
    @Column(length = 255)
    private String avatar;

    /** 部门 */
    @Column(length = 50)
    private String department;

    /**
     * 角色
     * ADMIN    - 管理员
     * USER     - 普通员工
     * ENGINEER - 工程师
     */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String role = "USER";

    /**
     * 账号状态
     * ENABLED  - 启用
     * DISABLED - 禁用
     */
    @Column(nullable = false, length = 10)
    @Builder.Default
    private String accountStatus = "ENABLED";

    /** 租户ID（null = 平台管理员） */
    private Long tenantId;

    /** 创建时间 */
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
