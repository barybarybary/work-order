package com.itheima.workorder1.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 消息通知实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "notification")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class Notification {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 接收人ID */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 通知标题 */
    @Column(nullable = false, length = 200)
    private String title;

    /** 通知内容 */
    @Column(columnDefinition = "TEXT")
    private String content;

    /**
     * 通知类型
     * ORDER_ASSIGNED  - 工单分配
     * ORDER_COMPLETED - 工单完成
     * COMMENT_ADDED   - 新留言
     * SYSTEM_NOTICE   - 系统通知
     */
    @Column(length = 30)
    @Builder.Default
    private String type = "SYSTEM_NOTICE";

    /** 是否已读 */
    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private Boolean isRead = false;

    /** 关联业务ID（如工单ID） */
    @Column(name = "related_id")
    private Long relatedId;

    /** 租户ID */
    private Long tenantId;
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
