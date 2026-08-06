package com.itheima.workorder1.approval.business.overtime.dto;

import com.itheima.workorder1.approval.business.overtime.entity.OvertimeRequest;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor
public class OvertimeRequestVO {
    private Long id;
    private Long approvalInstanceId;
    private Long applicantId;
    private String applicantName;
    private String applicantDepartment;
    private LocalDate overtimeDate;
    private String startTime;
    private String endTime;
    private Double hours;
    private String reason;
    /** 审批状态（从 ApprovalInstance 同步） */
    private String status;
    private ApprovalInstanceVO approval;
    private LocalDateTime createdAt;

    public static OvertimeRequestVO fromEntity(OvertimeRequest r) {
        OvertimeRequestVO vo = new OvertimeRequestVO();
        vo.setId(r.getId()); vo.setApprovalInstanceId(r.getApprovalInstanceId());
        vo.setApplicantId(r.getApplicantId()); vo.setOvertimeDate(r.getOvertimeDate());
        vo.setStartTime(r.getStartTime()); vo.setEndTime(r.getEndTime());
        vo.setHours(r.getHours()); vo.setReason(r.getReason());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
