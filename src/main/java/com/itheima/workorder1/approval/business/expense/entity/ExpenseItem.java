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
 * 报销明细项实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "expense_item")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class ExpenseItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属报销单ID */
    @Column(name = "report_id", nullable = false)
    private Long reportId;

    /** 费用项名称（如: 机票、酒店、办公用品） */
    @Column(name = "item_name", nullable = false, length = 200)
    private String itemName;

    /** 金额 */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    /** 发票/凭证URL */
    @Column(name = "receipt_url", length = 500)
    private String receiptUrl;

    /** 租户ID */
    private Long tenantId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
