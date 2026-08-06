package com.itheima.workorder1.entity;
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
 * 工单实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "work_order")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class WorkOrder {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 工单编号（唯一） */
    @Column(nullable = false, unique = true, length = 32)
    private String orderNo;

    /** 工单标题 */
    @Column(nullable = false, length = 200)
    private String title;

    /** 工单内容/描述 */
    @Column(columnDefinition = "TEXT")
    private String content;

    /**
     * 工单状态
     * PENDING   - 待处理
     * PROCESSING - 处理中
     * COMPLETED - 已完成
     * CLOSED    - 已关闭
     */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING";

    /**
     * 优先级
     * LOW    - 低
     * MEDIUM - 中
     * HIGH   - 高
     * URGENT - 紧急
     */
    @Column(length = 10)
    @Builder.Default
    private String priority = "MEDIUM";

    /** 工单类型（如: 故障报修、需求申请、咨询等） */
    @Column(length = 30)
    private String type;

    /** 创建人 ID */
    @Column(name = "creator_id", nullable = false)
    private Long creatorId;

    /** 处理人 ID */
    @Column(name = "assignee_id")
    private Long assigneeId;

    /** 处理方案（工程师填写的解决方案） */
    @Column(columnDefinition = "TEXT")
    private String resolution;

    /** 评分（1-5 星评价） */
    private Integer rating;

    /** 评价内容 */
    @Column(length = 500)
    private String ratingComment;

    /** 评价时间 */
    private LocalDateTime ratedAt;

    /** 完成时间 */
    private LocalDateTime completedAt;

    /** 租户ID */
    private Long tenantId;
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
