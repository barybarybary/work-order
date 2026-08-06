package com.itheima.workorder1.approval.business.seal.dto;

import com.itheima.workorder1.approval.business.seal.entity.SealRequest;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor
public class SealRequestVO {
    private Long id;
    private Long approvalInstanceId;
    private Long applicantId;
    private String applicantName;
    private String applicantDepartment;
    private String sealType;
    private String purpose;
    private String fileName;
    private Integer copies;
    private String remark;
    /** 审批状态（从 ApprovalInstance 同步） */
    private String status;
    private ApprovalInstanceVO approval;
    private LocalDateTime createdAt;

    public static SealRequestVO fromEntity(SealRequest r) {
        SealRequestVO vo = new SealRequestVO();
        vo.setId(r.getId()); vo.setApprovalInstanceId(r.getApprovalInstanceId());
        vo.setApplicantId(r.getApplicantId()); vo.setSealType(r.getSealType());
        vo.setPurpose(r.getPurpose()); vo.setFileName(r.getFileName());
        vo.setCopies(r.getCopies()); vo.setRemark(r.getRemark());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
