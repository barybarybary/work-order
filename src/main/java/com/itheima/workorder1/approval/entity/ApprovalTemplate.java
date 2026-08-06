package com.itheima.workorder1.approval.entity;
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
 * 审批模板实体
 * 定义一类审批的节点链和表单结构（如：请假审批模板、报销审批模板）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "approval_template")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class ApprovalTemplate {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 模板名称 */
    @Column(nullable = false, length = 100)
    private String name;

    /** 模板描述 */
    @Column(length = 500)
    private String description;

    /**
     * 审批类别
     * LEAVE    - 请假
     * EXPENSE  - 报销
     * TRAVEL   - 出差
     * PURCHASE - 采购
     * OVERTIME - 加班
     * SEAL     - 用章
     * CUSTOM   - 自定义
     */
    @Column(nullable = false, length = 30)
    private String category;

    /**
     * 模板状态
     * ENABLED  - 启用
     * DISABLED - 禁用
     */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "ENABLED";

    /** 表单字段定义（JSON Schema 格式，描述申请人需要填写哪些字段） */
    @Column(name = "form_schema", columnDefinition = "JSON")
    private String formSchema;

    /** 租户ID */
    private Long tenantId;
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
