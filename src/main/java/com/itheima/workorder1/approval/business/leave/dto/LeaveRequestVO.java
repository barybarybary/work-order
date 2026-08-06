package com.itheima.workorder1.approval.business.leave.dto;

import com.itheima.workorder1.approval.business.leave.entity.LeaveRequest;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeaveRequestVO {

    private Long id;
    private Long approvalInstanceId;
    private Long applicantId;
    private String applicantName;
    private String applicantDepartment;
    private String leaveType;
    private LocalDate startDate;
    private LocalDate endDate;
    private Double days;
    private String reason;
    /** 审批状态（从 ApprovalInstance 同步） */
    private String status;
    /** 审批实例详情（含审批进度，仅详情接口填充） */
    private ApprovalInstanceVO approval;
    private LocalDateTime createdAt;

    public static LeaveRequestVO fromEntity(LeaveRequest r) {
        LeaveRequestVO vo = new LeaveRequestVO();
        vo.setId(r.getId());
        vo.setApprovalInstanceId(r.getApprovalInstanceId());
        vo.setApplicantId(r.getApplicantId());
        vo.setLeaveType(r.getLeaveType());
        vo.setStartDate(r.getStartDate());
        vo.setEndDate(r.getEndDate());
        vo.setDays(r.getDays());
        vo.setReason(r.getReason());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
