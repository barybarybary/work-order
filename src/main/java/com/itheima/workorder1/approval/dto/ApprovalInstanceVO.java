package com.itheima.workorder1.approval.dto;

import com.itheima.workorder1.approval.entity.ApprovalInstance;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 审批实例响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalInstanceVO {

    private Long id;
    private Long templateId;
    private String templateName;
    private Long applicantId;
    private String applicantName;
    private String applicantDepartment;
    private String title;
    private String formData;
    private String status;
    private Integer currentNodeOrder;
    private List<ApprovalRecordVO> records;
    private LocalDateTime submittedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * 从实体转换（不含申请人姓名和模板名称，需要外部填充）
     */
    public static ApprovalInstanceVO fromEntity(ApprovalInstance i) {
        ApprovalInstanceVO vo = new ApprovalInstanceVO();
        vo.setId(i.getId());
        vo.setTemplateId(i.getTemplateId());
        vo.setApplicantId(i.getApplicantId());
        vo.setTitle(i.getTitle());
        vo.setFormData(i.getFormData());
        vo.setStatus(i.getStatus());
        vo.setCurrentNodeOrder(i.getCurrentNodeOrder());
        vo.setSubmittedAt(i.getSubmittedAt());
        vo.setCompletedAt(i.getCompletedAt());
        vo.setCreatedAt(i.getCreatedAt());
        vo.setUpdatedAt(i.getUpdatedAt());
        return vo;
    }
}
