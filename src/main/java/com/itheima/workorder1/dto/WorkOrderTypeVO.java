package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.WorkOrderType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 工单类型响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkOrderTypeVO {

    private Long id;
    private String name;
    private String description;
    private String status;
    private String visibleDept;
    private String engineerDept;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static WorkOrderTypeVO fromEntity(WorkOrderType t) {
        WorkOrderTypeVO vo = new WorkOrderTypeVO();
        vo.setId(t.getId());
        vo.setName(t.getName());
        vo.setDescription(t.getDescription());
        vo.setStatus(t.getStatus());
        vo.setVisibleDept(t.getVisibleDept());
        vo.setEngineerDept(t.getEngineerDept());
        vo.setSortOrder(t.getSortOrder());
        vo.setCreatedAt(t.getCreatedAt());
        vo.setUpdatedAt(t.getUpdatedAt());
        return vo;
    }
}
