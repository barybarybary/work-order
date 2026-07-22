package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.ApprovalAttachment;
import com.itheima.workorder1.entity.KnowledgeAttachment;
import com.itheima.workorder1.entity.WorkOrderAttachment;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 附件响应 VO（工单/知识库通用）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttachmentVO {

    private Long id;
    private String fileName;
    private String fileUrl;
    private Long fileSize;
    private LocalDateTime createdAt;

    public static AttachmentVO fromWorkOrder(WorkOrderAttachment a) {
        return new AttachmentVO(a.getId(), a.getFileName(), a.getFileUrl(), a.getFileSize(), a.getCreatedAt());
    }

    public static AttachmentVO fromKnowledge(KnowledgeAttachment a) {
        return new AttachmentVO(a.getId(), a.getFileName(), a.getFileUrl(), a.getFileSize(), a.getCreatedAt());
    }

    public static AttachmentVO fromApproval(ApprovalAttachment a) {
        return new AttachmentVO(a.getId(), a.getFileName(), a.getFileUrl(), a.getFileSize(), a.getCreatedAt());
    }
}
