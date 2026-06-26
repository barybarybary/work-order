package com.itheima.workorder1.approval.dto;

import com.itheima.workorder1.approval.entity.ApprovalRecord;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 审批记录响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalRecordVO {

    private Long id;
    private Long instanceId;
    private Integer nodeOrder;
    private Long approverId;
    private String approverName;
    private String action;
    private String comment;
    private LocalDateTime createdAt;

    /**
     * 从实体转换（不含审批人姓名，需要外部填充）
     */
    public static ApprovalRecordVO fromEntity(ApprovalRecord r) {
        ApprovalRecordVO vo = new ApprovalRecordVO();
        vo.setId(r.getId());
        vo.setInstanceId(r.getInstanceId());
        vo.setNodeOrder(r.getNodeOrder());
        vo.setApproverId(r.getApproverId());
        vo.setAction(r.getAction());
        vo.setComment(r.getComment());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
