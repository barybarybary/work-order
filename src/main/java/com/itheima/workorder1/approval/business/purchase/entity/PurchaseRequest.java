package com.itheima.workorder1.approval.business.purchase.entity;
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
 * 采购申请实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "purchase_request")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class PurchaseRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "approval_instance_id", nullable = false)
    private Long approvalInstanceId;

    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    /**
     * 采购类别
     * EQUIPMENT - 设备
     * SOFTWARE  - 软件
     * SUPPLIES  - 耗材
     * SERVICE   - 服务
     * OTHER     - 其他
     */
    @Column(nullable = false, length = 20)
    private String category;

    /** 采购总金额 */
    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    /** 采购说明 */
    @Column(length = 500)
    private String description;

    /** 租户ID */
    private Long tenantId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
