package com.itheima.workorder1.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 知识库文章点赞记录实体
 * 防止用户重复点赞
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "knowledge_like",
       uniqueConstraints = @UniqueConstraint(columnNames = {"article_id", "user_id"}))
public class KnowledgeLike {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 文章ID */
    @Column(name = "article_id", nullable = false)
    private Long articleId;

    /** 点赞人ID */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 创建时间 */
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
