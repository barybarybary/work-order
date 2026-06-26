package com.itheima.workorder1.approval.dto;

import com.itheima.workorder1.approval.entity.ApprovalTemplate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 审批模板响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalTemplateVO {

    private Long id;
    private String name;
    private String description;
    private String category;
    private String status;
    private String formSchema;
    private List<ApprovalNodeVO> nodes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * 从实体转换（不含节点列表）
     */
    public static ApprovalTemplateVO fromEntity(ApprovalTemplate t) {
        ApprovalTemplateVO vo = new ApprovalTemplateVO();
        vo.setId(t.getId());
        vo.setName(t.getName());
        vo.setDescription(t.getDescription());
        vo.setCategory(t.getCategory());
        vo.setStatus(t.getStatus());
        vo.setFormSchema(t.getFormSchema());
        vo.setCreatedAt(t.getCreatedAt());
        vo.setUpdatedAt(t.getUpdatedAt());
        return vo;
    }
}
