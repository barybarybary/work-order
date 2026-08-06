package com.itheima.workorder1.approval.business.travel.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 出差申请实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "travel_request")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class TravelRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "approval_instance_id", nullable = false)
    private Long approvalInstanceId;

    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    /** 目的地 */
    @Column(nullable = false, length = 200)
    private String destination;

    /** 开始日期 */
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    /** 结束日期 */
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    /** 出差天数 */
    @Column(nullable = false)
    private Double days;

    /** 预算金额 */
    @Column(precision = 12, scale = 2)
    private BigDecimal budget;

    /** 出差事由 */
    @Column(length = 500)
    private String reason;

    /** 租户ID */
    private Long tenantId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
