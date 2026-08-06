package com.itheima.workorder1.approval.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 审批记录实体
 * 记录每个审批人在特定节点对某个实例的审批决定
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "approval_record")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class ApprovalRecord {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 审批实例ID */
    @Column(name = "instance_id", nullable = false)
    private Long instanceId;

    /** 所属节点序号 */
    @Column(name = "node_order", nullable = false)
    private Integer nodeOrder;

    /** 审批人ID */
    @Column(name = "approver_id", nullable = false)
    private Long approverId;

    /**
     * 审批动作
     * APPROVE  - 同意
     * REJECT   - 驳回
     * RETURN   - 退回（退回申请人修改后重新提交）
     * DELEGATE - 转交（转给其他人审批）
     * null     - 待处理（尚未操作）
     */
    @Column(length = 20)
    private String action;

    /** 审批意见 */
    @Column(length = 500)
    private String comment;

    /** 租户ID */
    private Long tenantId;
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
