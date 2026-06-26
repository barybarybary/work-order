package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.WorkOrderHistory;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 工单流转记录 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkOrderHistoryVO {

    private Long id;
    private Long workOrderId;
    private Long operatorId;
    private String operatorName;
    private String fromStatus;
    private String toStatus;
    private String remark;
    private LocalDateTime createdAt;

    public static WorkOrderHistoryVO fromEntity(WorkOrderHistory h) {
        WorkOrderHistoryVO vo = new WorkOrderHistoryVO();
        vo.setId(h.getId());
        vo.setWorkOrderId(h.getWorkOrderId());
        vo.setOperatorId(h.getOperatorId());
        vo.setFromStatus(h.getFromStatus());
        vo.setToStatus(h.getToStatus());
        vo.setRemark(h.getRemark());
        vo.setCreatedAt(h.getCreatedAt());
        return vo;
    }
}
