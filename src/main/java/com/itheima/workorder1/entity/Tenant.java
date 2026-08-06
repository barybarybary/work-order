package com.itheima.workorder1.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 企业租户
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tenant")
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 企业码（唯一，登录用） */
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    /** 企业名称 */
    @Column(nullable = false, length = 100)
    private String name;

    /** 状态: ACTIVE-正常, SUSPENDED-停用 */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "ACTIVE";

    /** 套餐等级（预留） */
    @Column(length = 20)
    private String packageLevel;

    /** AI 配额（预留） */
    private Long aiQuota;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
