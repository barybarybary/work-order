package com.itheima.workorder1.approval.business.announcement.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 公告实体
 * 创建 → 提交审批 → 审批通过 → 发布
 */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@Entity
@Table(name = "announcement")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class Announcement {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联审批实例ID（提交审批后才有） */
    @Column(name = "approval_instance_id")
    private Long approvalInstanceId;

    /** 发布人ID */
    @Column(name = "publisher_id", nullable = false)
    private Long publisherId;

    /** 公告标题 */
    @Column(nullable = false, length = 200)
    private String title;

    /** 公告内容 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /**
     * 公告状态
     * DRAFT           - 草稿
     * PENDING_APPROVAL - 待审批
     * PUBLISHED       - 已发布
     * ARCHIVED        - 已归档
     */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "DRAFT";

    /** 是否置顶 */
    @Column(name = "is_top", nullable = false)
    @Builder.Default
    private Boolean isTop = false;

    /** 发布时间 */
    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @CreationTimestamp @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
    /** 租户ID */
    private Long tenantId;

}
