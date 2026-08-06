package com.itheima.workorder1.approval.business.overtime.entity;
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
 * 加班申请实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "overtime_request")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class OvertimeRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "approval_instance_id", nullable = false)
    private Long approvalInstanceId;

    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    /** 加班日期 */
    @Column(name = "overtime_date", nullable = false)
    private LocalDate overtimeDate;

    /** 开始时间（如 18:00） */
    @Column(name = "start_time", nullable = false, length = 10)
    private String startTime;

    /** 结束时间（如 21:00） */
    @Column(name = "end_time", nullable = false, length = 10)
    private String endTime;

    /** 加班时长（小时） */
    @Column(nullable = false)
    private Double hours;

    /** 加班原因 */
    @Column(length = 500)
    private String reason;

    /** 租户ID */
    private Long tenantId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
