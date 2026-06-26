package com.itheima.workorder1.approval.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 审批节点模板实体
 * 定义审批链中一个节点的审批规则（如：直属上级审批、部门经理审批）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "approval_node")
public class ApprovalNode {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属模板ID */
    @Column(name = "template_id", nullable = false)
    private Long templateId;

    /** 节点名称（如: 直属上级审批、部门经理审批） */
    @Column(name = "node_name", nullable = false, length = 100)
    private String nodeName;

    /** 审批顺序（1/2/3...，同序号可配置多人审批） */
    @Column(name = "sequence_order", nullable = false)
    private Integer sequenceOrder;

    /**
     * 审批人类型
     * SPECIFIC_USER   - 指定人员（approverValue 为 userId）
     * ROLE_LEADER     - 部门领导（同部门且角色为 ADMIN 的用户）
     * ROLE_MANAGER    - 全局管理员（所有 ADMIN 角色用户）
     * DEPARTMENT_HEAD - 部门负责人（同部门且角色为 ADMIN 的用户）
     */
    @Column(name = "approver_type", nullable = false, length = 30)
    private String approverType;

    /** 审批人值（userId 或角色标识，与 approverType 配合使用） */
    @Column(name = "approver_value", length = 100)
    private String approverValue;

    /**
     * 签署类型
     * OR_SIGN  - 或签（同一节点任一审批人同意即可通过）
     * AND_SIGN - 会签（同一节点所有审批人必须全部同意）
     */
    @Column(name = "sign_type", nullable = false, length = 20)
    @Builder.Default
    private String signType = "OR_SIGN";

    /** 条件表达式（Groovy脚本，如 "amount > 5000"，为空表示必经节点） */
    @Column(name = "condition_expression", columnDefinition = "TEXT")
    private String conditionExpression;

    /** 逻辑删除标记：false-未删除, true-已删除 */
    @Column(name = "is_deleted", nullable = false)
    @Builder.Default
    private Boolean isDeleted = false;

    /** 创建时间 */
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
