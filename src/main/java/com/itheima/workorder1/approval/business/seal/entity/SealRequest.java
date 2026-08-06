package com.itheima.workorder1.approval.business.seal.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 用章申请实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "seal_request")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class SealRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "approval_instance_id", nullable = false)
    private Long approvalInstanceId;

    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    /**
     * 印章类型
     * OFFICIAL - 公章
     * CONTRACT - 合同章
     * FINANCE  - 财务章
     * LEGAL    - 法人章
     */
    @Column(name = "seal_type", nullable = false, length = 20)
    private String sealType;

    /** 用章用途 */
    @Column(nullable = false, length = 500)
    private String purpose;

    /** 文件名称 */
    @Column(name = "file_name", length = 200)
    private String fileName;

    /** 用章份数 */
    @Column(nullable = false)
    @Builder.Default
    private Integer copies = 1;

    /** 备注 */
    @Column(length = 500)
    private String remark;

    /** 租户ID */
    private Long tenantId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
