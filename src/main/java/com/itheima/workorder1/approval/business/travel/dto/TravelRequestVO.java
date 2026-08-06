package com.itheima.workorder1.approval.business.travel.dto;

import com.itheima.workorder1.approval.business.travel.entity.TravelRequest;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor
public class TravelRequestVO {
    private Long id;
    private Long approvalInstanceId;
    private Long applicantId;
    private String applicantName;
    private String applicantDepartment;
    private String destination;
    private LocalDate startDate;
    private LocalDate endDate;
    private Double days;
    private BigDecimal budget;
    private String reason;
    /** 审批状态（从 ApprovalInstance 同步） */
    private String status;
    private ApprovalInstanceVO approval;
    private LocalDateTime createdAt;

    public static TravelRequestVO fromEntity(TravelRequest r) {
        TravelRequestVO vo = new TravelRequestVO();
        vo.setId(r.getId());
        vo.setApprovalInstanceId(r.getApprovalInstanceId());
        vo.setApplicantId(r.getApplicantId());
        vo.setDestination(r.getDestination());
        vo.setStartDate(r.getStartDate());
        vo.setEndDate(r.getEndDate());
        vo.setDays(r.getDays());
        vo.setBudget(r.getBudget());
        vo.setReason(r.getReason());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
