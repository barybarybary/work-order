package com.itheima.workorder1.approval.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 待办/已办列表响应 VO
 * 用于"待我审批"和"我已处理"列表
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalPendingVO {

    private Long instanceId;
    private Long templateId;
    private String templateName;
    private Long applicantId;
    private String applicantName;
    private String applicantDepartment;
    private String title;
    private String formData;
    private String instanceStatus;
    /** 当前用户需要操作的审批记录ID（待办时有值，已办时为null） */
    private Long pendingRecordId;
    /** 当前用户的审批动作（已办时有值） */
    private String myAction;
    /** 当前用户的审批意见（已办时有值） */
    private String myComment;
    private LocalDateTime submittedAt;
    private LocalDateTime createdAt;
}
