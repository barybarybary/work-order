package com.itheima.workorder1.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 工单沟通留言实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "comment")
public class Comment {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联工单ID */
    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId;

    /** 留言人ID */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 留言内容 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** 创建时间 */
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
