package com.itheima.workorder1.approval.business.expense.dto;

import com.itheima.workorder1.approval.business.expense.entity.ExpenseReport;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseReportVO {

    private Long id;
    private Long approvalInstanceId;
    private Long applicantId;
    private String applicantName;
    private String applicantDepartment;
    private String category;
    private BigDecimal totalAmount;
    private String description;
    /** 审批状态（从 ApprovalInstance 同步） */
    private String status;
    private List<ExpenseItemVO> items;
    /** 审批实例详情（仅详情接口填充） */
    private ApprovalInstanceVO approval;
    private LocalDateTime createdAt;

    public static ExpenseReportVO fromEntity(ExpenseReport r) {
        ExpenseReportVO vo = new ExpenseReportVO();
        vo.setId(r.getId());
        vo.setApprovalInstanceId(r.getApprovalInstanceId());
        vo.setApplicantId(r.getApplicantId());
        vo.setCategory(r.getCategory());
        vo.setTotalAmount(r.getTotalAmount());
        vo.setDescription(r.getDescription());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
