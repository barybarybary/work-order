-- ============================================================
-- 企协 OfficeHub - 数据库初始化脚本 (Flyway V1 Schema)
-- 数据库名称: work_order_db
-- 说明: 由 init.sql 迁移而来，引入多租户 tenant_id 列
-- ============================================================

-- ============================================================
-- 1. 用户表
-- ============================================================
CREATE TABLE IF NOT EXISTS `user` (
    `id`             BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `username`       VARCHAR(50)     NOT NULL                 COMMENT '用户名（唯一）',
    `password`       VARCHAR(200)    NOT NULL                 COMMENT '密码（加密存储）',
    `email`          VARCHAR(100)    DEFAULT NULL             COMMENT '邮箱',
    `phone`          VARCHAR(20)     DEFAULT NULL             COMMENT '手机号',
    `avatar`         VARCHAR(255)    DEFAULT NULL             COMMENT '头像URL',
    `department`     VARCHAR(50)     DEFAULT NULL             COMMENT '部门',
    `role`           VARCHAR(20)     NOT NULL DEFAULT 'USER'  COMMENT '角色: PLATFORM_ADMIN-平台管理员, ADMIN-管理员, USER-普通员工, ENGINEER-工程师',
    `account_status` VARCHAR(10)     NOT NULL DEFAULT 'ENABLED' COMMENT '账号状态: ENABLED-启用, DISABLED-禁用',
    `tenant_id`      BIGINT          DEFAULT NULL             COMMENT '租户ID（NULL=平台管理员）',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_role` (`role`),
    KEY `idx_account_status` (`account_status`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ============================================================
-- 2. 工单表
-- ============================================================
CREATE TABLE IF NOT EXISTS `work_order` (
    `id`             BIGINT         NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `order_no`       VARCHAR(32)    NOT NULL                 COMMENT '工单编号（唯一）',
    `title`          VARCHAR(200)   NOT NULL                 COMMENT '工单标题',
    `content`        TEXT           DEFAULT NULL             COMMENT '工单内容/描述',
    `status`         VARCHAR(20)    NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING-待处理, PROCESSING-处理中, COMPLETED-已完成, CLOSED-已关闭',
    `priority`       VARCHAR(10)    DEFAULT 'MEDIUM'         COMMENT '优先级: LOW-低, MEDIUM-中, HIGH-高, URGENT-紧急',
    `type`           VARCHAR(30)    DEFAULT NULL             COMMENT '工单类型: 故障报修, 需求申请, 咨询等',
    `creator_id`     BIGINT         NOT NULL                 COMMENT '创建人ID',
    `assignee_id`    BIGINT         DEFAULT NULL             COMMENT '处理人ID',
    `resolution`     TEXT           DEFAULT NULL             COMMENT '处理方案（工程师填写）',
    `rating`         INT            DEFAULT NULL             COMMENT '评分（1-5星评价）',
    `rating_comment` VARCHAR(500)   DEFAULT NULL             COMMENT '评价内容',
    `rated_at`       DATETIME       DEFAULT NULL             COMMENT '评价时间',
    `completed_at`   DATETIME       DEFAULT NULL             COMMENT '完成时间',
    `tenant_id`      BIGINT         DEFAULT NULL             COMMENT '租户ID',
    `created_at`     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_status` (`status`),
    KEY `idx_priority` (`priority`),
    KEY `idx_type` (`type`),
    KEY `idx_creator_id` (`creator_id`),
    KEY `idx_assignee_id` (`assignee_id`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单表';

-- ============================================================
-- 3. 工单沟通留言表
-- ============================================================
CREATE TABLE IF NOT EXISTS `comment` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `work_order_id` BIGINT      NOT NULL                 COMMENT '关联工单ID',
    `user_id`       BIGINT      NOT NULL                 COMMENT '留言人ID',
    `content`       TEXT        NOT NULL                 COMMENT '留言内容',
    `tenant_id`     BIGINT      DEFAULT NULL             COMMENT '租户ID',
    `created_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_work_order_id` (`work_order_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单沟通留言表';

-- ============================================================
-- 4. 工单流转记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `work_order_history` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `work_order_id` BIGINT       NOT NULL                 COMMENT '关联工单ID',
    `operator_id`   BIGINT       NOT NULL                 COMMENT '操作人ID',
    `from_status`   VARCHAR(20)  DEFAULT NULL             COMMENT '变更前状态',
    `to_status`     VARCHAR(20)  NOT NULL                 COMMENT '变更后状态',
    `remark`        VARCHAR(500) DEFAULT NULL             COMMENT '操作备注',
    `tenant_id`     BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_work_order_id` (`work_order_id`),
    KEY `idx_operator_id` (`operator_id`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单流转记录表';

-- ============================================================
-- 5. 消息通知表
-- ============================================================
CREATE TABLE IF NOT EXISTS `notification` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`    BIGINT       NOT NULL                 COMMENT '接收人ID',
    `title`      VARCHAR(200) NOT NULL                 COMMENT '通知标题',
    `content`    TEXT         DEFAULT NULL             COMMENT '通知内容',
    `type`       VARCHAR(30)  DEFAULT 'SYSTEM_NOTICE'  COMMENT '通知类型: ORDER_ASSIGNED, ORDER_COMPLETED, COMMENT_ADDED, SYSTEM_NOTICE',
    `is_read`    TINYINT(1)   NOT NULL DEFAULT 0       COMMENT '是否已读: 0-未读, 1-已读',
    `related_id` BIGINT       DEFAULT NULL             COMMENT '关联业务ID',
    `tenant_id`  BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_is_read` (`is_read`),
    KEY `idx_type` (`type`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息通知表';

-- ============================================================
-- 6. 知识库文章表
-- ============================================================
CREATE TABLE IF NOT EXISTS `knowledge_article` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `title`      VARCHAR(200) NOT NULL                 COMMENT '文章标题',
    `content`    TEXT         NOT NULL                 COMMENT '文章内容',
    `summary`    VARCHAR(500) DEFAULT NULL             COMMENT '文章摘要',
    `category`   VARCHAR(30)  DEFAULT NULL             COMMENT '分类: TECH-技术, BIZ-业务, FAQ-常见问题, GUIDE-操作指南',
    `author_id`  BIGINT       NOT NULL                 COMMENT '作者ID',
    `status`     VARCHAR(20)  NOT NULL DEFAULT 'PUBLISHED' COMMENT '状态: DRAFT-草稿, PUBLISHED-已发布, ARCHIVED-已归档',
    `view_count` INT          DEFAULT 0               COMMENT '浏览次数',
    `like_count` INT          DEFAULT 0               COMMENT '点赞次数',
    `tenant_id`  BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_category` (`category`),
    KEY `idx_author_id` (`author_id`),
    KEY `idx_status` (`status`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库文章表';

-- ============================================================
-- 7. 知识库文章点赞记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `knowledge_like` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `article_id` BIGINT   NOT NULL                 COMMENT '文章ID',
    `user_id`    BIGINT   NOT NULL                 COMMENT '点赞人ID',
    `tenant_id`  BIGINT   DEFAULT NULL             COMMENT '租户ID',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_article_user` (`article_id`, `user_id`),
    KEY `idx_article_id` (`article_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库文章点赞记录表';

-- ============================================================
-- 8. 系统操作日志表
-- ============================================================
CREATE TABLE IF NOT EXISTS `operation_log` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`    BIGINT      DEFAULT NULL             COMMENT '操作人ID',
    `username`   VARCHAR(50) DEFAULT NULL             COMMENT '操作人用户名',
    `action`     VARCHAR(30) NOT NULL                 COMMENT '操作类型',
    `module`     VARCHAR(20) DEFAULT NULL             COMMENT '操作模块: ORDER, USER, KNOWLEDGE, SYSTEM',
    `target_id`  BIGINT      DEFAULT NULL             COMMENT '操作目标ID',
    `detail`     TEXT        DEFAULT NULL             COMMENT '操作详情（JSON格式）',
    `ip_address` VARCHAR(45) DEFAULT NULL             COMMENT '操作IP地址',
    `tenant_id`  BIGINT      DEFAULT NULL             COMMENT '租户ID',
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_action` (`action`),
    KEY `idx_module` (`module`),
    KEY `idx_target_id` (`target_id`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统操作日志表';

-- ============================================================
-- 9. 工单类型表
-- ============================================================
CREATE TABLE IF NOT EXISTS `work_order_type` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `name`          VARCHAR(50)  NOT NULL                 COMMENT '类型名称',
    `description`   VARCHAR(200) DEFAULT NULL             COMMENT '类型描述',
    `status`        VARCHAR(10)  NOT NULL DEFAULT 'ENABLED' COMMENT '状态: ENABLED-启用, DISABLED-禁用',
    `visible_dept`  VARCHAR(255) DEFAULT NULL             COMMENT '可见部门(逗号分隔, ALL=全部)',
    `engineer_dept` VARCHAR(50)  DEFAULT NULL             COMMENT '默认处理工程师部门',
    `sort_order`    INT          DEFAULT 0               COMMENT '排序号',
    `tenant_id`     BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`),
    KEY `idx_sort_order` (`sort_order`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单类型表';

-- ============================================================
-- 10. 工单附件表
-- ============================================================
CREATE TABLE IF NOT EXISTS `work_order_attachment` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `work_order_id` BIGINT       NOT NULL                 COMMENT '关联工单ID',
    `file_name`     VARCHAR(200) DEFAULT NULL             COMMENT '文件名',
    `file_url`      VARCHAR(500) NOT NULL                 COMMENT '文件URL',
    `file_size`     BIGINT       DEFAULT NULL             COMMENT '文件大小(字节)',
    `tenant_id`     BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_work_order_id` (`work_order_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单附件表';

-- ============================================================
-- 11. 知识库文章附件表
-- ============================================================
CREATE TABLE IF NOT EXISTS `knowledge_attachment` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `article_id` BIGINT       NOT NULL                 COMMENT '关联文章ID',
    `file_name`  VARCHAR(200) DEFAULT NULL             COMMENT '文件名',
    `file_url`   VARCHAR(500) NOT NULL                 COMMENT '文件URL',
    `file_size`  BIGINT       DEFAULT NULL             COMMENT '文件大小(字节)',
    `tenant_id`  BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_article_id` (`article_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库文章附件表';

-- ============================================================
-- 12. 审批模板表
-- ============================================================
CREATE TABLE IF NOT EXISTS `approval_template` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `name`        VARCHAR(100) NOT NULL                 COMMENT '模板名称',
    `description` VARCHAR(500) DEFAULT NULL             COMMENT '模板描述',
    `category`    VARCHAR(30)  NOT NULL                 COMMENT '审批类别: LEAVE-请假, EXPENSE-报销, TRAVEL-出差, PURCHASE-采购, OVERTIME-加班, SEAL-用章, CUSTOM-自定义',
    `status`      VARCHAR(20)  NOT NULL DEFAULT 'ENABLED' COMMENT '模板状态: ENABLED-启用, DISABLED-禁用',
    `form_schema` JSON         DEFAULT NULL             COMMENT '表单字段定义(JSON Schema)',
    `tenant_id`   BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_category` (`category`),
    KEY `idx_status` (`status`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批模板表';

-- ============================================================
-- 13. 审批节点模板表 (不增加 tenant_id，通过 template_id 继承租户)
-- ============================================================
CREATE TABLE IF NOT EXISTS `approval_node` (
    `id`                   BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `template_id`          BIGINT       NOT NULL                 COMMENT '所属模板ID',
    `node_name`            VARCHAR(100) NOT NULL                 COMMENT '节点名称(如: 直属上级审批)',
    `sequence_order`       INT          NOT NULL                 COMMENT '审批顺序(1/2/3..., 同序号可同级多人审批)',
    `approver_type`        VARCHAR(30)  NOT NULL                 COMMENT '审批人类型: SPECIFIC_USER-指定人员, ROLE_LEADER-部门领导, ROLE_MANAGER-全局管理员, DEPARTMENT_HEAD-部门负责人',
    `approver_value`       VARCHAR(100) DEFAULT NULL             COMMENT '审批人值(userId或其他标识)',
    `sign_type`            VARCHAR(20)  NOT NULL DEFAULT 'OR_SIGN' COMMENT '签署类型: OR_SIGN-或签, AND_SIGN-会签',
    `condition_expression` TEXT         DEFAULT NULL             COMMENT '条件表达式(如amount > 5000), 为空表示必经节点',
    `is_deleted`           TINYINT(1)   NOT NULL DEFAULT 0       COMMENT '逻辑删除: 0-未删除, 1-已删除',
    `created_at`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_template_id` (`template_id`),
    KEY `idx_sequence_order` (`sequence_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批节点模板表';

-- ============================================================
-- 14. 审批实例表
-- ============================================================
CREATE TABLE IF NOT EXISTS `approval_instance` (
    `id`                 BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `template_id`        BIGINT       NOT NULL                 COMMENT '所属模板ID',
    `applicant_id`       BIGINT       NOT NULL                 COMMENT '申请人ID',
    `title`              VARCHAR(200) NOT NULL                 COMMENT '审批标题',
    `form_data`          JSON         DEFAULT NULL             COMMENT '表单数据(JSON)',
    `status`             VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT '审批状态: DRAFT-草稿, APPROVING-审批中, APPROVED-已通过, REJECTED-已驳回, WITHDRAWN-已撤回',
    `current_node_order` INT          DEFAULT 0                COMMENT '当前审批节点序号(0=未开始)',
    `submitted_at`       DATETIME     DEFAULT NULL             COMMENT '提交时间',
    `completed_at`       DATETIME     DEFAULT NULL             COMMENT '完成时间',
    `tenant_id`          BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_template_id` (`template_id`),
    KEY `idx_applicant_id` (`applicant_id`),
    KEY `idx_status` (`status`),
    KEY `idx_current_node_order` (`current_node_order`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批实例表';

-- ============================================================
-- 15. 审批记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `approval_record` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `instance_id` BIGINT       NOT NULL                 COMMENT '审批实例ID',
    `node_order`  INT          NOT NULL                 COMMENT '所属节点序号',
    `approver_id` BIGINT       NOT NULL                 COMMENT '审批人ID',
    `action`      VARCHAR(20)  DEFAULT NULL             COMMENT '审批动作: APPROVE-同意, REJECT-驳回, RETURN-退回, DELEGATE-转交, null-待处理',
    `comment`     VARCHAR(500) DEFAULT NULL             COMMENT '审批意见',
    `tenant_id`   BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_instance_id` (`instance_id`),
    KEY `idx_approver_id` (`approver_id`),
    KEY `idx_action` (`action`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批记录表';

-- ============================================================
-- 16. 请假申请表
-- ============================================================
CREATE TABLE IF NOT EXISTS `leave_request` (
    `id`                   BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `approval_instance_id` BIGINT       DEFAULT NULL             COMMENT '关联审批实例ID',
    `applicant_id`         BIGINT       NOT NULL                 COMMENT '申请人ID',
    `leave_type`           VARCHAR(20)  NOT NULL                 COMMENT '请假类型: SICK-病假, PERSONAL-事假, ANNUAL-年假, MARRIAGE-婚假, MATERNITY-产假, OTHER-其他',
    `start_date`           DATE         NOT NULL                 COMMENT '开始日期',
    `end_date`             DATE         NOT NULL                 COMMENT '结束日期',
    `days`                 DOUBLE       NOT NULL                 COMMENT '请假天数',
    `reason`               VARCHAR(500) DEFAULT NULL             COMMENT '请假事由',
    `tenant_id`            BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_approval_instance_id` (`approval_instance_id`),
    KEY `idx_applicant_id` (`applicant_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='请假申请表';

-- ============================================================
-- 17. 报销申请表
-- ============================================================
CREATE TABLE IF NOT EXISTS `expense_report` (
    `id`                   BIGINT         NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `approval_instance_id` BIGINT         DEFAULT NULL             COMMENT '关联审批实例ID',
    `applicant_id`         BIGINT         NOT NULL                 COMMENT '申请人ID',
    `category`             VARCHAR(20)    NOT NULL                 COMMENT '报销类别: TRAVEL-差旅费, OFFICE-办公用品, ENTERTAIN-招待费, TRANSPORT-交通费, OTHER-其他',
    `total_amount`         DECIMAL(12,2)  NOT NULL                 COMMENT '报销总金额',
    `description`          VARCHAR(500)   DEFAULT NULL             COMMENT '报销说明',
    `tenant_id`            BIGINT         DEFAULT NULL             COMMENT '租户ID',
    `created_at`           DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_approval_instance_id` (`approval_instance_id`),
    KEY `idx_applicant_id` (`applicant_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='报销申请表';

-- ============================================================
-- 18. 报销明细表
-- ============================================================
CREATE TABLE IF NOT EXISTS `expense_item` (
    `id`          BIGINT         NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `report_id`   BIGINT         NOT NULL                 COMMENT '所属报销单ID',
    `item_name`   VARCHAR(200)   NOT NULL                 COMMENT '费用项名称(如: 机票、酒店)',
    `amount`      DECIMAL(12,2)  NOT NULL                 COMMENT '金额',
    `receipt_url` VARCHAR(500)   DEFAULT NULL             COMMENT '发票/凭证URL',
    `tenant_id`   BIGINT         DEFAULT NULL             COMMENT '租户ID',
    `created_at`  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_report_id` (`report_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='报销明细表';

-- 19. 出差申请表
CREATE TABLE IF NOT EXISTS `travel_request` (
    `id`                   BIGINT         NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `approval_instance_id` BIGINT         NOT NULL                 COMMENT '关联审批实例ID',
    `applicant_id`         BIGINT         NOT NULL                 COMMENT '申请人ID',
    `destination`          VARCHAR(200)   NOT NULL                 COMMENT '目的地',
    `start_date`           DATE           NOT NULL                 COMMENT '开始日期',
    `end_date`             DATE           NOT NULL                 COMMENT '结束日期',
    `days`                 DOUBLE         NOT NULL                 COMMENT '出差天数',
    `budget`               DECIMAL(12,2)  DEFAULT NULL             COMMENT '预算金额',
    `reason`               VARCHAR(500)   DEFAULT NULL             COMMENT '出差事由',
    `tenant_id`            BIGINT         DEFAULT NULL             COMMENT '租户ID',
    `created_at`           DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_approval_instance_id` (`approval_instance_id`),
    KEY `idx_applicant_id` (`applicant_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='出差申请表';

-- 20. 加班申请表
CREATE TABLE IF NOT EXISTS `overtime_request` (
    `id`                   BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `approval_instance_id` BIGINT       NOT NULL                 COMMENT '关联审批实例ID',
    `applicant_id`         BIGINT       NOT NULL                 COMMENT '申请人ID',
    `overtime_date`        DATE         NOT NULL                 COMMENT '加班日期',
    `start_time`           VARCHAR(10)  NOT NULL                 COMMENT '开始时间(如18:00)',
    `end_time`             VARCHAR(10)  NOT NULL                 COMMENT '结束时间(如21:00)',
    `hours`                DOUBLE       NOT NULL                 COMMENT '加班时长(小时)',
    `reason`               VARCHAR(500) DEFAULT NULL             COMMENT '加班原因',
    `tenant_id`            BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_approval_instance_id` (`approval_instance_id`),
    KEY `idx_applicant_id` (`applicant_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='加班申请表';

-- 21. 采购申请表
CREATE TABLE IF NOT EXISTS `purchase_request` (
    `id`                   BIGINT         NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `approval_instance_id` BIGINT         NOT NULL                 COMMENT '关联审批实例ID',
    `applicant_id`         BIGINT         NOT NULL                 COMMENT '申请人ID',
    `category`             VARCHAR(20)    NOT NULL                 COMMENT '类别: EQUIPMENT-设备, SOFTWARE-软件, SUPPLIES-耗材, SERVICE-服务, OTHER-其他',
    `total_amount`         DECIMAL(12,2)  NOT NULL                 COMMENT '采购总金额',
    `description`          VARCHAR(500)   DEFAULT NULL             COMMENT '采购说明',
    `tenant_id`            BIGINT         DEFAULT NULL             COMMENT '租户ID',
    `created_at`           DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_approval_instance_id` (`approval_instance_id`),
    KEY `idx_applicant_id` (`applicant_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='采购申请表';

-- 22. 采购明细表
CREATE TABLE IF NOT EXISTS `purchase_item` (
    `id`            BIGINT         NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `request_id`    BIGINT         NOT NULL                 COMMENT '所属采购单ID',
    `item_name`     VARCHAR(200)   NOT NULL                 COMMENT '物品名称',
    `specification` VARCHAR(200)   DEFAULT NULL             COMMENT '规格型号',
    `quantity`      INT            NOT NULL                 COMMENT '数量',
    `unit_price`    DECIMAL(12,2)  NOT NULL                 COMMENT '单价',
    `tenant_id`     BIGINT         DEFAULT NULL             COMMENT '租户ID',
    `created_at`    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_request_id` (`request_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='采购明细表';

-- 23. 用章申请表
CREATE TABLE IF NOT EXISTS `seal_request` (
    `id`                   BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `approval_instance_id` BIGINT       NOT NULL                 COMMENT '关联审批实例ID',
    `applicant_id`         BIGINT       NOT NULL                 COMMENT '申请人ID',
    `seal_type`            VARCHAR(20)  NOT NULL                 COMMENT '印章类型: OFFICIAL-公章, CONTRACT-合同章, FINANCE-财务章, LEGAL-法人章',
    `purpose`              VARCHAR(500) NOT NULL                 COMMENT '用章用途',
    `file_name`            VARCHAR(200) DEFAULT NULL             COMMENT '文件名称',
    `copies`               INT          NOT NULL DEFAULT 1       COMMENT '用章份数',
    `remark`               VARCHAR(500) DEFAULT NULL             COMMENT '备注',
    `tenant_id`            BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_approval_instance_id` (`approval_instance_id`),
    KEY `idx_applicant_id` (`applicant_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用章申请表';

-- 24. 公告表
CREATE TABLE IF NOT EXISTS `announcement` (
    `id`                   BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `approval_instance_id` BIGINT       DEFAULT NULL             COMMENT '关联审批实例ID',
    `publisher_id`         BIGINT       NOT NULL                 COMMENT '发布人ID',
    `title`                VARCHAR(200) NOT NULL                 COMMENT '公告标题',
    `content`              TEXT         NOT NULL                 COMMENT '公告内容',
    `status`               VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT-草稿, PENDING_APPROVAL-待审批, PUBLISHED-已发布, ARCHIVED-已归档',
    `is_top`               TINYINT(1)   NOT NULL DEFAULT 0       COMMENT '是否置顶',
    `published_at`         DATETIME     DEFAULT NULL             COMMENT '发布时间',
    `tenant_id`            BIGINT       DEFAULT NULL             COMMENT '租户ID',
    `created_at`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`),
    KEY `idx_publisher_id` (`publisher_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告表';

-- ============================================================
-- 25. 部门表 (由实体生成，补充 tenant_id)
-- ============================================================
CREATE TABLE IF NOT EXISTS `department` (
    `id`         bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`       varchar(100)  COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '部门名称',
    `parent_id`  bigint        DEFAULT NULL COMMENT '上级部门ID（null表示顶级）',
    `description` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '部门描述',
    `sort_order` int           DEFAULT '0' COMMENT '排序号',
    `status`     varchar(10)   COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED/DISABLED',
    `tenant_id`  bigint        DEFAULT NULL COMMENT '租户ID',
    `created_at` datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_status` (`status`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='部门表';

-- ============================================================
-- 26. 合同审批表 (由实体生成，补充 tenant_id)
-- ============================================================
CREATE TABLE IF NOT EXISTS `contract_request` (
    `id`                   bigint         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `approval_instance_id` bigint         DEFAULT NULL COMMENT '关联审批实例ID',
    `applicant_id`         bigint         NOT NULL COMMENT '申请人ID',
    `contract_title`       varchar(200)   COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '合同名称',
    `party_b`              varchar(200)   COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '对方公司',
    `contract_amount`      decimal(12,2)  COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '合同金额',
    `contract_type`        varchar(30)    COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '合同类型: SALES-销售, PURCHASE-采购, SERVICE-服务, NDA-保密, OTHER-其他',
    `start_date`           date           DEFAULT NULL COMMENT '开始日期',
    `end_date`             date           DEFAULT NULL COMMENT '结束日期',
    `payment_terms`        varchar(500)   COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '付款方式',
    `key_clauses`          text           COLLATE utf8mb4_unicode_ci COMMENT '关键条款',
    `remark`               varchar(500)   COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
    `contract_file`        varchar(500)   COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '合同文件URL',
    `tenant_id`            bigint         DEFAULT NULL COMMENT '租户ID',
    `created_at`           datetime       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_approval_instance_id` (`approval_instance_id`),
    KEY `idx_applicant_id` (`applicant_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='合同审批表';

-- ============================================================
-- 27. AI生成的工单报表 (由实体生成，补充 tenant_id)
-- ============================================================
CREATE TABLE IF NOT EXISTS `work_order_report` (
    `id`         bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `title`      varchar(200)  COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '报表标题',
    `content`    mediumtext    COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Markdown 正文',
    `start_date` date          NOT NULL COMMENT '统计起始日期',
    `end_date`   date          NOT NULL COMMENT '统计截止日期',
    `scope`      varchar(20)   COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '范围: ALL/PERSONAL/DEPARTMENT',
    `creator_id` bigint        DEFAULT NULL COMMENT '创建人ID',
    `tenant_id`  bigint        DEFAULT NULL COMMENT '租户ID',
    `created_at` datetime      DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    PRIMARY KEY (`id`),
    KEY `idx_creator` (`creator_id`),
    KEY `idx_date` (`start_date`,`end_date`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI生成的工单报表';

-- ============================================================
-- 28. 审批附件表 (由实体生成，补充 tenant_id)
-- ============================================================
CREATE TABLE IF NOT EXISTS `approval_attachment` (
    `id`          bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `target_type` varchar(30)   COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '目标类型: LEAVE/EXPENSE/TRAVEL/OVERTIME/PURCHASE/SEAL/ANNOUNCEMENT',
    `target_id`   bigint        NOT NULL COMMENT '目标实体ID',
    `file_name`   varchar(200)  COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文件名',
    `file_url`    varchar(500)  COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文件URL',
    `file_size`   bigint        DEFAULT NULL COMMENT '文件大小(字节)',
    `uploader_id` bigint        DEFAULT NULL COMMENT '上传人ID',
    `tenant_id`   bigint        DEFAULT NULL COMMENT '租户ID',
    `created_at`  datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_target` (`target_type`,`target_id`),
    KEY `idx_target_type` (`target_type`),
    KEY `idx_target_id` (`target_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批附件表';

-- ============================================================
-- 29. 企业租户表
-- ============================================================
CREATE TABLE IF NOT EXISTS `tenant` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `code`          VARCHAR(30)  NOT NULL                 COMMENT '企业码（唯一，登录用）',
    `name`          VARCHAR(100) NOT NULL                 COMMENT '企业名称',
    `status`        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE-正常, SUSPENDED-停用',
    `package_level` VARCHAR(20)  DEFAULT NULL             COMMENT '套餐等级（预留）',
    `ai_quota`      BIGINT       DEFAULT NULL             COMMENT 'AI 配额（预留）',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='企业租户表';

-- ============================================================
-- 30. 成员邀请表
-- ============================================================
CREATE TABLE IF NOT EXISTS `invite` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `tenant_id`  BIGINT       NOT NULL                 COMMENT '目标租户ID',
    `email`      VARCHAR(100) NOT NULL                 COMMENT '被邀请人邮箱',
    `token`      VARCHAR(64)  NOT NULL                 COMMENT '邀请令牌',
    `role`       VARCHAR(20)  NOT NULL DEFAULT 'USER'  COMMENT '授予角色',
    `status`     VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING-待接受, ACCEPTED-已接受, EXPIRED-已过期',
    `expires_at` DATETIME     NOT NULL                 COMMENT '过期时间',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_token` (`token`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='成员邀请表';

-- ============================================================
-- 31. AI 用量日志表
-- ============================================================
CREATE TABLE IF NOT EXISTS `ai_usage_log` (
    `id`                BIGINT      NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `tenant_id`         BIGINT      NOT NULL                 COMMENT '租户ID',
    `user_id`           BIGINT      DEFAULT NULL             COMMENT '调用者ID',
    `feature`           VARCHAR(30) NOT NULL                 COMMENT '功能: chat/auto-assign/insight/report',
    `model`             VARCHAR(50) DEFAULT NULL             COMMENT '模型名',
    `prompt_tokens`     INT         DEFAULT 0               COMMENT '输入 token 数',
    `completion_tokens` INT         DEFAULT 0               COMMENT '输出 token 数',
    `created_at`        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_tenant_id` (`tenant_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 用量日志表';
