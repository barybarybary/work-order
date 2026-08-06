package com.itheima.workorder1.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 工单类型实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "work_order_type")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class WorkOrderType {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 类型名称 */
    @Column(nullable = false, length = 50)
    private String name;

    /** 类型描述 */
    @Column(length = 200)
    private String description;

    /**
     * 状态
     * ENABLED  - 启用
     * DISABLED - 禁用
     */
    @Column(nullable = false, length = 10)
    @Builder.Default
    private String status = "ENABLED";

    /** 可见部门（逗号分隔，如: 市场部,人事部；NULL/ALL 表示全部可见） */
    @Column(name = "visible_dept", length = 255)
    private String visibleDept;

    /** 默认处理工程师部门（IT部门/运维部/研发部/产品部） */
    @Column(name = "engineer_dept", length = 50)
    private String engineerDept;

    /** 排序号 */
    @Column(name = "sort_order")
    @Builder.Default
    private Integer sortOrder = 0;

    /** 租户ID */
    private Long tenantId;
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
