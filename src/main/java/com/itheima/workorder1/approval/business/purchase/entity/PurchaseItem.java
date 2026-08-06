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
 * 采购明细项实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "purchase_item")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class PurchaseItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 所属采购单ID */
    @Column(name = "request_id", nullable = false)
    private Long requestId;

    /** 物品名称 */
    @Column(name = "item_name", nullable = false, length = 200)
    private String itemName;

    /** 规格型号 */
    @Column(length = 200)
    private String specification;

    /** 数量 */
    @Column(nullable = false)
    private Integer quantity;

    /** 单价 */
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    /** 租户ID */
    private Long tenantId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
