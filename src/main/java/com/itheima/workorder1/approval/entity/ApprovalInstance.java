package com.itheima.workorder1.approval.entity;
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
 * 审批实例实体
 * 记录用户的一次审批提交及其流转状态
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "approval_instance")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class ApprovalInstance {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属模板ID */
    @Column(name = "template_id", nullable = false)
    private Long templateId;

    /** 申请人ID */
    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    /** 审批标题（如: 张三的年假申请(6月25-27日)） */
    @Column(nullable = false, length = 200)
    private String title;

    /** 表单数据（JSON格式，申请人填写的字段值） */
    @Column(name = "form_data", columnDefinition = "JSON")
    private String formData;

    /**
     * 审批状态
     * DRAFT     - 草稿（尚未提交）
     * APPROVING - 审批中
     * APPROVED  - 已通过
     * REJECTED  - 已驳回
     * WITHDRAWN - 已撤回
     */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "DRAFT";

    /** 当前审批节点序号（0=未开始） */
    @Column(name = "current_node_order")
    @Builder.Default
    private Integer currentNodeOrder = 0;

    /** 提交时间 */
    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    /** 完成时间（通过或驳回的时间） */
    @Column(name = "completed_at")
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
