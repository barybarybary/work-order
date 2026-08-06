package com.itheima.workorder1.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * AI 生成的工单报表实体
 * <p>
 * 每次调用 /api/ai/report/weekly 或 /generate 完成后，
 * 将 AI 生成的 Markdown 全文持久化到此表，方便历史回溯。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "work_order_report")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class WorkOrderReport {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 报表标题（由 AI 生成，如"全公司IT服务台工单周报"） */
    @Column(nullable = false, length = 200)
    private String title;

    /** 报表正文（Markdown 格式） */
    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String content;

    /** 统计起始日期 */
    @Column(nullable = false)
    private LocalDate startDate;

    /** 统计截止日期 */
    @Column(nullable = false)
    private LocalDate endDate;

    /** 报表范围：ALL / PERSONAL / DEPARTMENT */
    @Column(nullable = false, length = 20)
    private String scope;

    /** 创建人 ID */
    @Column(name = "creator_id")
    private Long creatorId;

    /** 租户ID */
    private Long tenantId;
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
