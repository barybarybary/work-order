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
 * 知识库文章实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "knowledge_article")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class KnowledgeArticle {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 文章标题 */
    @Column(nullable = false, length = 200)
    private String title;

    /** 文章内容 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** 文章摘要 */
    @Column(length = 500)
    private String summary;

    /**
     * 文章分类
     * TECH   - 技术类
     * BIZ    - 业务类
     * FAQ    - 常见问题
     * GUIDE  - 操作指南
     */
    @Column(length = 30)
    private String category;

    /** 作者ID */
    @Column(name = "author_id", nullable = false)
    private Long authorId;

    /**
     * 状态
     * DRAFT     - 草稿
     * PUBLISHED - 已发布
     * ARCHIVED  - 已归档
     */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PUBLISHED";

    /** 浏览次数 */
    @Column(name = "view_count")
    @Builder.Default
    private Integer viewCount = 0;

    /** 点赞次数 */
    @Column(name = "like_count")
    @Builder.Default
    private Integer likeCount = 0;

    /** 租户ID */
    private Long tenantId;
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
