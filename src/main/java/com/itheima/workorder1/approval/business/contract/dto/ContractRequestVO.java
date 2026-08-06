package com.itheima.workorder1.approval.business.contract.dto;

import com.itheima.workorder1.approval.business.contract.entity.ContractRequest;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContractRequestVO {

    private Long id;
    private Long approvalInstanceId;
    private Long applicantId;
    private String applicantName;
    private String applicantDepartment;
    private String contractTitle;
    private String partyB;
    private BigDecimal contractAmount;
    private String contractType;
    private LocalDate startDate;
    private LocalDate endDate;
    private String paymentTerms;
    private String keyClauses;
    private String remark;
    private String contractFile;
    /** 审批实例详情（含审批进度） */
    private ApprovalInstanceVO approval;
    private LocalDateTime createdAt;

    public static ContractRequestVO fromEntity(ContractRequest r) {
        ContractRequestVO vo = new ContractRequestVO();
        vo.setId(r.getId());
        vo.setApprovalInstanceId(r.getApprovalInstanceId());
        vo.setApplicantId(r.getApplicantId());
        vo.setContractTitle(r.getContractTitle());
        vo.setPartyB(r.getPartyB());
        vo.setContractAmount(r.getContractAmount());
        vo.setContractType(r.getContractType());
        vo.setStartDate(r.getStartDate());
        vo.setEndDate(r.getEndDate());
        vo.setPaymentTerms(r.getPaymentTerms());
        vo.setKeyClauses(r.getKeyClauses());
        vo.setRemark(r.getRemark());
        vo.setContractFile(r.getContractFile());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
