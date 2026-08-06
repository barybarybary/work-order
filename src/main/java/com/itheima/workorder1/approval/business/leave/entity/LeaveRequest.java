package com.itheima.workorder1.approval.business.leave.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 请假申请实体
 * 存储请假业务特有字段，审批流程复用 ApprovalInstance
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "leave_request")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class LeaveRequest {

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
     * 请假类型
     * SICK    - 病假
     * PERSONAL - 事假
     * ANNUAL  - 年假
     * MARRIAGE - 婚假
     * MATERNITY - 产假
     * OTHER   - 其他
     */
    @Column(name = "leave_type", nullable = false, length = 20)
    private String leaveType;

    /** 开始日期 */
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    /** 结束日期 */
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    /** 请假天数 */
    @Column(nullable = false)
    private Double days;

    /** 请假事由 */
    @Column(length = 500)
    private String reason;

    /** 租户ID */
    private Long tenantId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
