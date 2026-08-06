package com.itheima.workorder1.entity;
import org.hibernate.annotations.Filter;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 系统操作日志实体
 * 记录所有用户操作行为，用于审计和追溯
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "operation_log")
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
public class OperationLog {

    /** 主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 操作人ID */
    @Column(name = "user_id")
    private Long userId;

    /** 操作人用户名（冗余字段，便于查询） */
    @Column(length = 50)
    private String username;

    /**
     * 操作类型
     * CREATE_ORDER  - 创建工单
     * UPDATE_ORDER  - 更新工单
     * ASSIGN_ORDER  - 分配工单
     * ACCEPT_ORDER  - 接单
     * COMPLETE_ORDER - 完结工单
     * REJECT_ORDER  - 驳回工单
     * CLOSE_ORDER   - 关闭工单
     * ADD_COMMENT   - 添加留言
     * USER_LOGIN    - 用户登录
     * USER_LOGOUT   - 用户登出
     * CREATE_USER   - 创建用户
     * UPDATE_USER   - 更新用户
     * DELETE_USER   - 删除用户
     * TOGGLE_USER   - 启用/禁用用户
     * RESET_PASSWORD - 重置密码
     * CHANGE_PASSWORD - 修改密码
     * CREATE_ARTICLE - 创建文章
     * UPDATE_ARTICLE - 更新文章
     * DELETE_ARTICLE - 删除文章
     */
    @Column(nullable = false, length = 30)
    private String action;

    /**
     * 操作模块
     * ORDER  - 工单
     * USER   - 用户
     * KNOWLEDGE - 知识库
     * SYSTEM - 系统
     */
    @Column(length = 20)
    private String module;

    /** 操作目标ID */
    @Column(name = "target_id")
    private Long targetId;

    /** 操作详情（JSON格式） */
    @Column(columnDefinition = "TEXT")
    private String detail;

    /** 操作IP地址 */
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    /** 租户ID */
    private Long tenantId;
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
