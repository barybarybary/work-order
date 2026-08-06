package com.itheima.workorder1.approval.business.purchase.dto;

import com.itheima.workorder1.approval.business.purchase.entity.PurchaseRequest;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor
public class PurchaseRequestVO {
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
    private List<PurchaseItemVO> items;
    private ApprovalInstanceVO approval;
    private LocalDateTime createdAt;

    public static PurchaseRequestVO fromEntity(PurchaseRequest r) {
        PurchaseRequestVO vo = new PurchaseRequestVO();
        vo.setId(r.getId()); vo.setApprovalInstanceId(r.getApprovalInstanceId());
        vo.setApplicantId(r.getApplicantId()); vo.setCategory(r.getCategory());
        vo.setTotalAmount(r.getTotalAmount()); vo.setDescription(r.getDescription());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
