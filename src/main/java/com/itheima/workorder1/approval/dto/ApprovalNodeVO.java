package com.itheima.workorder1.approval.dto;

import com.itheima.workorder1.approval.entity.ApprovalNode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 审批节点响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalNodeVO {

    private Long id;
    private Long templateId;
    private String nodeName;
    private Integer sequenceOrder;
    private String approverType;
    private String approverValue;
    private String signType;
    private String conditionExpression;
    private LocalDateTime createdAt;

    /**
     * 从实体转换
     */
    public static ApprovalNodeVO fromEntity(ApprovalNode n) {
        ApprovalNodeVO vo = new ApprovalNodeVO();
        vo.setId(n.getId());
        vo.setTemplateId(n.getTemplateId());
        vo.setNodeName(n.getNodeName());
        vo.setSequenceOrder(n.getSequenceOrder());
        vo.setApproverType(n.getApproverType());
        vo.setApproverValue(n.getApproverValue());
        vo.setSignType(n.getSignType());
        vo.setConditionExpression(n.getConditionExpression());
        vo.setCreatedAt(n.getCreatedAt());
        return vo;
    }
}
