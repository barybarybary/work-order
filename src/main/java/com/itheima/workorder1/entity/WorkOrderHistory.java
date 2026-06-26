package com.itheima.workorder1.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 工单流转记录实体
 * 记录工单每次状态变更的历史
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "work_order_history")
public class WorkOrderHistory {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联工单ID */
    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId;

    /** 操作人ID */
    @Column(name = "operator_id", nullable = false)
    private Long operatorId;

    /** 变更前状态 */
    @Column(name = "from_status", length = 20)
    private String fromStatus;

    /** 变更后状态 */
    @Column(name = "to_status", nullable = false, length = 20)
    private String toStatus;

    /** 操作备注 */
    @Column(length = 500)
    private String remark;

    /** 创建时间 */
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
