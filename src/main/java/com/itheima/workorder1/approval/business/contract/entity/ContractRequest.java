package com.itheima.workorder1.approval.business.contract.entity;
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

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "contract_request")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class ContractRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "approval_instance_id")
    private Long approvalInstanceId;

    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    @Column(name = "contract_title", nullable = false, length = 200)
    private String contractTitle;

    @Column(name = "party_b", nullable = false, length = 200)
    private String partyB;

    @Column(name = "contract_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal contractAmount;

    @Column(name = "contract_type", nullable = false, length = 30)
    private String contractType;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "payment_terms", length = 500)
    private String paymentTerms;

    @Column(name = "key_clauses", columnDefinition = "TEXT")
    private String keyClauses;

    @Column(length = 500)
    private String remark;

    @Column(name = "contract_file", length = 500)
    private String contractFile;

    /** 租户ID */
    private Long tenantId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
