package com.itheima.workorder1.approval.business.expense.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 报销申请实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "expense_report")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class ExpenseReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联审批实例ID */
    @Column(name = "approval_instance_id", nullable = false)
    private Long approvalInstanceId;

    /** 申请人ID */
    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    /**
     * 报销类别
     * TRAVEL   - 差旅费
     * OFFICE   - 办公用品
     * ENTERTAIN - 招待费
     * TRANSPORT - 交通费
     * OTHER    - 其他
     */
    @Column(nullable = false, length = 20)
    private String category;

    /** 报销总金额 */
    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    /** 报销说明 */
    @Column(length = 500)
    private String description;

    /** 租户ID */
    private Long tenantId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
