# Phase 0 — 多租户隔离底座 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把单租户 OA 改造成"共享库 + tenant_id"的多租户底座：引入 Flyway、加租户表、全部业务表加 `tenant_id`、`TenantContext` + Hibernate `@Filter` 强制隔离、JWT 携带租户、登录支持企业码、平台管理员角色、隔离性测试兜底。

**Architecture:** 单 MySQL 共享库，所有业务表增加 `tenant_id` 列。`TenantContext`（ThreadLocal）由认证过滤器从数据库用户写入；AOP 切面在每次 Repository 调用前启用 Hibernate `@Filter`，保证"任何查询都自动追加 `tenant_id = ?`"；平台管理员租户为 NULL 时切面放行（可见全量）。JWT 增加 `tenantId` claim 供前端展示；数据权威源始终是数据库用户行。

**Tech Stack:** Spring Boot 3.4 / Java 17 / Spring Data JPA / Hibernate 6 / Spring AOP / Flyway 10 / MySQL 8 / jjwt 0.12

## Global Constraints

- Java 版本 17，Spring Boot 3.4.0，与 `pom.xml` 保持一致。
- 沿用现有代码风格：实体用 Lombok `@Data/@Builder`，字段名驼峰自动映射下划线列名（如 `creatorId` → `creator_id`），Repository 继承 `JpaRepository`。
- 租户隔离**唯一权威来源**是数据库 `user.tenant_id`，JWT 中的 `tenantId` 仅供展示，不作权限判断。
- 平台管理员：`role = PLATFORM_ADMIN`，`tenant_id = NULL`；租户成员 `tenant_id` 非空。
- 隔离性验收标准：租户 A 的任何查询都拿不到租户 B 的数据；无租户上下文（平台管理员/登录阶段）放行。
- 所有 SQL 变更走 Flyway 迁移，禁止再靠 `init.sql` 重建表。

---

## Task 1: 引入 Flyway 与数据库迁移脚本

**Files:**
- Modify: `D:\work-order-1\pom.xml`（新增 flyway-core、flyway-mysql）
- Create: `D:\work-order-1\src\main\resources\db\migration\V1__init_schema.sql`
- Create: `D:\work-order-1\src\main\resources\db\migration\V2__seed_data.sql`
- Modify: `D:\work-order-1\src\main\resources\application.properties`
- Modify: `D:\work-order-1\deploy\application-prod.properties`

**Interfaces:**
- Produces: 数据库含 `tenant`/`invite`/`ai_usage_log` 三张新表；全部业务表含 `tenant_id` 列；`user` 表含 `tenant_id` 列；种子数据在默认租户（id=1）下；平台管理员 `platform` 用户（`role=PLATFORM_ADMIN, tenant_id=NULL`）。后续所有任务依赖这套 schema。

- [ ] **Step 1: 在 pom.xml 的 `<dependencies>` 末尾、`spring-boot-starter-test` 之前，添加 Flyway 依赖**

```xml
        <!-- Flyway 数据库迁移 -->
        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-mysql</artifactId>
        </dependency>
```

- [ ] **Step 2: 创建 `V1__init_schema.sql`——复制 `init.sql` 全文作为基础，按下面清单修改**

以 `D:\work-order-1\src\main\resources\init.sql` 的内容为基础。**必须做的修改：**

1. **删除**开头两行 `CREATE DATABASE IF NOT EXISTS ...` 与 `USE work_order_db;`（Flyway 运行在数据源所在库，不需要建库/切库）。
2. **`user` 表**整体替换为（新增 `tenant_id` 列 + 索引，角色注释补充 PLATFORM_ADMIN）：

```sql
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
```

3. **文件末尾追加**三张新表：

```sql
-- ============================================================
-- 25. 企业租户表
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
-- 26. 成员邀请表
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
-- 27. AI 用量日志表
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
```

4. **给下列每张表的字段区末尾（`PRIMARY KEY` 之前）插入一行** `    \`tenant_id\` BIGINT DEFAULT NULL COMMENT '租户ID',`，并在表尾（最后一个 `KEY` 之后、`) ENGINE=...` 之前）加一行 `    KEY \`idx_tenant_id\` (\`tenant_id\`),`：
   `work_order`、`comment`、`work_order_history`、`notification`、`knowledge_article`、`knowledge_like`、`operation_log`、`work_order_type`、`work_order_attachment`、`knowledge_attachment`、`approval_template`、`approval_instance`、`approval_record`、`leave_request`、`expense_report`、`expense_item`、`travel_request`、`overtime_request`、`purchase_request`、`purchase_item`、`seal_request`、`announcement`。
5. **`approval_node` 不加** `tenant_id`（通过 `template_id` 继承租户），保持原样。
6. **四张"有实体但 SQL 里没有建表语句"的表**（`department`、`contract_request`、`work_order_report`、`approval_attachment`）：在 V1 中**补全建表语句**，同样带 `tenant_id` 列 + `idx_tenant_id` 索引。用下述方式生成它们的 DDL（不要手写猜列）：

```bash
# 临时把 application.properties 的 spring.jpa.hibernate.ddl-auto 改成 update，
# 启动一次应用让 Hibernate 按实体建出这 4 张表，然后：
mysql -uroot -p123456 work_order_db -e "SHOW CREATE TABLE department\G"
# 把 SHOW CREATE TABLE 输出的 CREATE TABLE 语句复制进 V1，
# 并把 ddl-auto 改回 none。
```
> 若 `approval_attachment` 表已存在于现有开发库（由旧 `ddl-auto=update` 建的），直接用 `SHOW CREATE TABLE approval_attachment\G` 导出即可。

- [ ] **Step 3: 创建 `V2__seed_data.sql`——种子数据迁移到默认租户**

1. 文件开头插入默认租户 + 平台管理员：

```sql
-- ============================================================
-- 默认租户 + 平台管理员
-- ============================================================
INSERT INTO `tenant` (`id`, `code`, `name`, `status`) VALUES
(1, 'DEFAULT', '默认企业', 'ACTIVE');

-- 平台管理员：tenant_id = NULL，登录不需要企业码，密码 123456
INSERT INTO `user` (`id`, `username`, `password`, `email`, `role`, `account_status`, `tenant_id`) VALUES
(1000, 'platform', '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'platform@company.com', 'PLATFORM_ADMIN', 'ENABLED', NULL)
ON DUPLICATE KEY UPDATE `username` = `username`;
```

2. 将 `D:\work-order-1\src\main\resources\data.sql` 的内容复制进来，做以下修改：
   - 删除开头 `SET NAMES utf8mb4;` 与 `USE work_order_db;` 之外的所有内容？**不要整删**——具体是：删除 `USE work_order_db;` 一行（保留 `SET NAMES utf8mb4;` 无害）；**删除整个"清除旧数据"块**（DELETE 与 ALTER AUTO_INCREMENT 语句，共 24 行）；**删除文件末尾的 SELECT 统计块**（`SELECT '用户表' ...` 那段）。
   - 所有 `INSERT INTO \`user\`` 行，在 `account_status` 字段后补 `\`tenant_id\`` 并给每行末尾加 `, 1`。
   - `work_order_type`、`work_order`、`comment`、`work_order_history`、`notification`、`knowledge_article`、`knowledge_like`、`operation_log`、`work_order_attachment`、`knowledge_attachment` 的 INSERT 同理补 `tenant_id` 列并赋 `1`（在列清单末尾加 `\`tenant_id\``，VALUES 每行末尾加 `, 1`）。
3. 再复制 `D:\work-order-1\src\main\resources\data-supplement.sql` 追加到同文件后面，做同样处理：
   - 删除 `SET NAMES utf8mb4;` 之外不影响，保留；**删除开头的 DELETE 块**（`approval_record`...`department` 那组 DELETE）。
   - `department`、`approval_template`、`leave_request`、`expense_report`、`expense_item`、`approval_instance`、`announcement` 的 INSERT 补 `tenant_id` 列并赋 `1`。
   - `approval_node`、`approval_record` **不加** `tenant_id`（继承）。
   - 保留末尾所有 `UPDATE ... SET approval_instance_id ...` 关联语句。

> 说明：`department`/`contract_request`/`work_order_report`/`approval_attachment` 的种子数据当前不在 SQL 里，可留空，不影响本阶段验收。

- [ ] **Step 4: 修改 `application.properties`**

删除/替换以下行（当前 28-35 行）：

```properties
# 删除（被 Flyway 取代）：
# spring.jpa.defer-datasource-initialization=true
# spring.sql.init.mode=always
# spring.sql.init.encoding=utf-8
# spring.sql.init.schema-locations=classpath:init.sql
# spring.sql.init.data-locations=classpath:data.sql,classpath:data-supplement.sql
```

替换为：

```properties
# ==================== Flyway 数据库迁移 ====================
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
spring.flyway.baseline-on-migrate=true
spring.flyway.baseline-version=0
spring.flyway.encoding=utf-8
```

- [ ] **Step 5: 修改 `deploy/application-prod.properties`**

```properties
# 将：spring.jpa.hibernate.ddl-auto=update
# 改为：spring.jpa.hibernate.ddl-auto=none
# 并追加：
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
spring.flyway.baseline-on-migrate=true
spring.flyway.baseline-version=0
spring.flyway.encoding=utf-8
```

- [ ] **Step 6: 重建开发库并启动应用验证**

```bash
mysql -uroot -p123456 -e "DROP DATABASE IF EXISTS work_order_db; CREATE DATABASE work_order_db DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_unicode_ci;"
mvn -q spring-boot:run
```

期望：应用启动成功，日志出现 `Flyway ... Successfully applied 2 migrations`；`flyway_schema_history` 表生成。再验证数据：

```bash
mysql -uroot -p123456 work_order_db -e "SELECT COUNT(*) FROM tenant; SELECT username, role, tenant_id FROM user WHERE username IN ('platform','admin'); SELECT COUNT(*) FROM work_order WHERE tenant_id=1;"
```

期望：`tenant` 1 行；`platform` 用户 `role=PLATFORM_ADMIN, tenant_id=NULL`、`admin` 用户 `tenant_id=1`；`work_order` 全部 `tenant_id=1`。

- [ ] **Step 7: 提交**

```bash
git add pom.xml src/main/resources/db/migration src/main/resources/application.properties deploy/application-prod.properties
git commit -m "feat(tenant): 引入 Flyway 迁移，建租户表并为全部业务表加 tenant_id"
```

---

## Task 2: Tenant 实体、TenantRepository、TenantContext

**Files:**
- Create: `D:\work-order-1\src\main\java\com\itheima\workorder1\entity\Tenant.java`
- Create: `D:\work-order-1\src\main\java\com\itheima\workorder1\repository\TenantRepository.java`
- Create: `D:\work-order-1\src\main\java\com\itheima\workorder1\config\TenantContext.java`

**Interfaces:**
- Produces: `Tenant` 实体（表 `tenant`）；`TenantRepository.findByCode(String)`；`TenantContext.setTenantId(Long)/getTenantId()/clear()`。Task 4 用 `findByCode`，Task 5 用 `TenantContext`。

- [ ] **Step 1: 创建 Tenant 实体**

`D:\work-order-1\src\main\java\com\itheima\workorder1\entity\Tenant.java`：

```java
package com.itheima.workorder1.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 企业租户
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tenant")
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 企业码（唯一，登录用） */
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    /** 企业名称 */
    @Column(nullable = false, length = 100)
    private String name;

    /** 状态: ACTIVE-正常, SUSPENDED-停用 */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "ACTIVE";

    /** 套餐等级（预留） */
    @Column(length = 20)
    private String packageLevel;

    /** AI 配额（预留） */
    private Long aiQuota;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 2: 创建 TenantRepository**

`D:\work-order-1\src\main\java\com\itheima\workorder1\repository\TenantRepository.java`：

```java
package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 企业租户 Repository
 */
@Repository
public interface TenantRepository extends JpaRepository<Tenant, Long> {

    /** 根据企业码查询 */
    Optional<Tenant> findByCode(String code);

    /** 判断企业码是否已存在 */
    boolean existsByCode(String code);
}
```

- [ ] **Step 3: 创建 TenantContext**

`D:\work-order-1\src\main\java\com\itheima\workorder1\config\TenantContext.java`：

```java
package com.itheima.workorder1.config;

/**
 * 租户上下文（ThreadLocal）
 * 由认证过滤器写入，Repository 隔离切面读取。
 * tenantId 为 null 表示平台管理员/无租户场景（隔离切面放行）。
 */
public final class TenantContext {

    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setTenantId(Long tenantId) {
        TENANT_ID.set(tenantId);
    }

    public static Long getTenantId() {
        return TENANT_ID.get();
    }

    public static void clear() {
        TENANT_ID.remove();
    }
}
```

- [ ] **Step 4: 编译验证**

```bash
mvn -q -DskipTests compile
```

期望：`BUILD SUCCESS`，无编译错误。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/itheima/workorder1/entity/Tenant.java src/main/java/com/itheima/workorder1/repository/TenantRepository.java src/main/java/com/itheima/workorder1/config/TenantContext.java
git commit -m "feat(tenant): 新增 Tenant 实体、TenantRepository 与 TenantContext"
```

---

## Task 3: 隔离层核心——User 加 tenantId + Hibernate @Filter + AOP 切面

**Files:**
- Modify: `D:\work-order-1\pom.xml`（新增 spring-boot-starter-aop）
- Modify: `D:\work-order-1\src\main\java\com\itheima\workorder1\entity\User.java`
- Create: `D:\work-order-1\src\main\java\com\itheima\workorder1\config\TenantFilterAspect.java`
- Create: `D:\work-order-1\src\test\java\com\itheima\workorder1\TenantIsolationTest.java`

**Interfaces:**
- Consumes: `TenantContext`（Task 2）、`TenantRepository`（Task 2）、`UserRepository`。
- Produces: `@FilterDef(name="tenantFilter")` + `@Filter(name="tenantFilter", condition="tenant_id = :tenantId")` 注册在 `User` 实体上；`TenantFilterAspect` 在所有 `*Repository` 方法执行前自动启停过滤。Task 6 复用同一 `@Filter` 注解加到其余实体。

- [ ] **Step 1: 在 pom.xml 添加 spring-boot-starter-aop**

在 `<dependencies>` 末尾（flyway-mysql 之后）添加：

```xml
        <!-- Spring AOP（租户隔离切面） -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-aop</artifactId>
        </dependency>
```

- [ ] **Step 2: 修改 User 实体——加 tenantId 字段与过滤注解**

在 `D:\work-order-1\src\main\java\com\itheima\workorder1\entity\User.java`：

1. 把 import 区 `import org.hibernate.annotations.CreationTimestamp;` 后面追加：

```java
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;
```

2. 类注解 `@Table(name = "user")` 之后追加（声明过滤器定义 + 在 User 上启用）：

```java
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = Long.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
```

3. 在 `accountStatus` 字段之后、`createdAt` 之前插入字段：

```java
    /** 租户ID（null = 平台管理员） */
    private Long tenantId;
```

- [ ] **Step 3: 创建 TenantFilterAspect**

`D:\work-order-1\src\main\java\com\itheima\workorder1\config\TenantFilterAspect.java`：

```java
package com.itheima.workorder1.config;

import jakarta.persistence.EntityManager;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

/**
 * 租户隔离强制切面
 * 在任意 Repository 方法执行前启用 Hibernate @Filter("tenantFilter")，
 * 保证所有查询自动追加 tenant_id = ? 条件；TenantContext 为空（平台管理员）时放行。
 */
@Aspect
@Component
public class TenantFilterAspect {

    private static final String FILTER_NAME = "tenantFilter";

    private final EntityManager entityManager;

    public TenantFilterAspect(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Around("execution(* com.itheima.workorder1..*Repository.*(..))")
    public Object applyTenantFilter(ProceedingJoinPoint pjp) throws Throwable {
        Long tenantId = TenantContext.getTenantId();
        Session session = entityManager.unwrap(Session.class);
        try {
            if (tenantId != null) {
                session.enableFilter(FILTER_NAME)
                        .setParameter("tenantId", tenantId);
            } else {
                session.disableFilter(FILTER_NAME);
            }
            return pjp.proceed();
        } finally {
            session.disableFilter(FILTER_NAME);
        }
    }
}
```

- [ ] **Step 4: 写隔离测试（先失败）**

`D:\work-order-1\src\test\java\com\itheima\workorder1\TenantIsolationTest.java`：

```java
package com.itheima.workorder1;

import com.itheima.workorder1.config.TenantContext;
import com.itheima.workorder1.entity.Tenant;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.TenantRepository;
import com.itheima.workorder1.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 租户隔离集成测试：依赖本地 MySQL + Redis（与开发环境一致）。
 * 用随机后缀保证可重复运行。
 */
@SpringBootTest
class TenantIsolationTest {

    @Autowired
    private TenantRepository tenantRepository;
    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void userRepositoryQueriesAreTenantScoped() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String userA = "iso_a_" + suffix;
        String userB = "iso_b_" + suffix;

        Tenant tenantA = tenantRepository.save(
                Tenant.builder().code("isoA_" + suffix).name("隔离A").build());
        Tenant tenantB = tenantRepository.save(
                Tenant.builder().code("isoB_" + suffix).name("隔离B").build());

        userRepository.save(User.builder()
                .username(userA).password("x").tenantId(tenantA.getId()).role("USER").build());
        userRepository.save(User.builder()
                .username(userB).password("x").tenantId(tenantB.getId()).role("USER").build());

        TenantContext.setTenantId(tenantA.getId());
        List<String> namesA = userRepository.findAll().stream().map(User::getUsername).toList();
        assertThat(namesA).contains(userA).doesNotContain(userB);

        TenantContext.setTenantId(tenantB.getId());
        List<String> namesB = userRepository.findAll().stream().map(User::getUsername).toList();
        assertThat(namesB).contains(userB).doesNotContain(userA);

        TenantContext.clear();
        List<String> namesAll = userRepository.findAll().stream().map(User::getUsername).toList();
        assertThat(namesAll).contains(userA, userB);
    }
}
```

> 前置条件：本地 MySQL（`work_order_db`，Task 1 已迁移）与 Redis（`localhost:6379`）可连。若测试连不上 Redis，把 `application.properties` 的 Redis 密码留空并在本地起一个空密码 Redis。

- [ ] **Step 5: 运行测试，确认当前因无隔离而失败**

```bash
mvn test -Dtest=TenantIsolationTest -q
```

期望：失败——`namesA` 里同时出现 `iso_a_*` 与 `iso_b_*`，`doesNotContain(userB)` 断言报错。（说明此时隔离未生效，符合预期。）

> 若测试直接通过，说明 Hibernate `@Filter` 被意外匹配（不太可能），跳到 Step 8 并说明。

- [ ] **Step 6: 实现最小隔离（上面 Step 2/3 的代码即实现），再跑测试**

```bash
mvn test -Dtest=TenantIsolationTest -q
```

期望：通过——`namesA` 只含 `iso_a_*`，`namesB` 只含 `iso_b_*`，`namesAll` 两者都有。

> 若仍失败：检查 `@Filter` 是否真正加到了 `User` 上（重启 IDE 缓存），以及切面是否被 AOP 代理（日志 `logging.level.com.itheima.workorder1=debug` 可看到切面日志可另加）。备选方案：若 `entityManager.unwrap(Session.class)` 在无事务时抛异常，把切面方法改成先 `entityManager.getEntityManagerFactory()` 不可行——改为在 `@Service` 层事务方法内调用（本测试直接调 Repository 方法，由 `SimpleJpaRepository` 内部自建事务，unwrap 会拿到同一 session）。

- [ ] **Step 7: 运行全部测试，确认无回归**

```bash
mvn test -q
```

期望：`TenantIsolationTest` 与 `WorkOrder1ApplicationTests` 均通过。

- [ ] **Step 8: 提交**

```bash
git add pom.xml src/main/java/com/itheima/workorder1/entity/User.java src/main/java/com/itheima/workorder1/config/TenantFilterAspect.java src/test/java/com/itheima/workorder1/TenantIsolationTest.java
git commit -m "feat(tenant): User 加 tenantId + Hibernate @Filter + AOP 强制租户隔离"
```

---

## Task 4: JWT 携带 tenantId + 登录支持企业码

**Files:**
- Modify: `D:\work-order-1\src\main\java\com\itheima\workorder1\util\JwtUtil.java`
- Modify: `D:\work-order-1\src\main\java\com\itheima\workorder1\dto\LoginDTO.java`
- Modify: `D:\work-order-1\src\main\java\com\itheima\workorder1\service\impl\UserServiceImpl.java`
- Modify: `D:\work-order-1\src\main\java\com\itheima\workorder1\dto\UserVO.java`

**Interfaces:**
- Consumes: `TenantRepository.findByCode`（Task 2）、`User.tenantId`（Task 3）。
- Produces: `JwtUtil.generateToken(Long, String, Long)` 三参重载；`JwtUtil.getTenantId(String)`；`LoginDTO.tenantCode`；`UserVO.tenantId`。Task 5 用 `JwtUtil.getTenantId`（可选）与 `User.tenantId`。

- [ ] **Step 1: 修改 JwtUtil——生成与解析 tenantId**

在 `D:\work-order-1\src\main\java\com\itheima\workorder1\util\JwtUtil.java`：

把 `generateToken(Long userId, String role)` 替换为：

```java
    /** 生成 Access Token（12 小时有效），tenantId 为 null（平台管理员）时存空串 */
    public String generateToken(Long userId, String role, Long tenantId) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + 12 * 3600 * 1000L);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .claim("tenantId", tenantId == null ? "" : String.valueOf(tenantId))
                .issuedAt(now)
                .expiration(exp)
                .signWith(key)
                .compact();
    }
```

在 `getRole` 之后追加：

```java
    /** 从 Token 提取租户ID（无租户返回 null） */
    public Long getTenantId(String token) {
        String v = parseToken(token).get("tenantId", String.class);
        return (v == null || v.isBlank()) ? null : Long.valueOf(v);
    }
```

- [ ] **Step 2: 修改 LoginDTO——增加 tenantCode**

在 `D:\work-order-1\src\main\java\com\itheima\workorder1\dto\LoginDTO.java` 的 `password` 字段之后追加：

```java
    /** 企业码（可选；平台管理员/旧账号可不填） */
    private String tenantCode;
```

- [ ] **Step 3: 修改 UserServiceImpl——注入 TenantRepository 并改造 login**

在 `D:\work-order-1\src\main\java\com\itheima\workorder1\service\impl\UserServiceImpl.java`：

1. import 追加：

```java
import com.itheima.workorder1.entity.Tenant;
import com.itheima.workorder1.repository.TenantRepository;
```

2. 字段区（`userRepository` 之后）追加：

```java
    private final TenantRepository tenantRepository;
```

3. 在 `login` 方法里，把"查找到用户之后"的代码（`log.info("查找到用户...")` 之前的 `User user = ...` 块之后）追加租户校验，并把生成 token 那一行改成带租户。将现有这段：

```java
        User user = userRepository.findByUsername(account)
                .or(() -> userRepository.findByEmail(account))
                .orElseThrow(() -> {
                    log.warn("登录失败-账号不存在: account={}", account);
                    return new RuntimeException("用户名或密码错误");
                });
```

替换为：

```java
        User user = userRepository.findByUsername(account)
                .or(() -> userRepository.findByEmail(account))
                .orElseThrow(() -> {
                    log.warn("登录失败-账号不存在: account={}", account);
                    return new RuntimeException("用户名或密码错误");
                });

        // 企业码校验：填了企业码则必须匹配用户所属租户
        if (StringUtils.isNotBlank(dto.getTenantCode())) {
            Tenant tenant = tenantRepository.findByCode(dto.getTenantCode())
                    .orElseThrow(() -> new RuntimeException("企业不存在: " + dto.getTenantCode()));
            if (!tenant.getId().equals(user.getTenantId())) {
                log.warn("登录失败-账号不属于该企业: username={}, tenantCode={}",
                        user.getUsername(), dto.getTenantCode());
                throw new RuntimeException("该账号不属于该企业");
            }
        }
```

并将这一行：

```java
        String token = jwtUtil.generateToken(user.getId(), user.getRole());
```

替换为：

```java
        String token = jwtUtil.generateToken(user.getId(), user.getRole(), user.getTenantId());
```

- [ ] **Step 4: 修改 UserVO——增加 tenantId**

在 `D:\work-order-1\src\main\java\com\itheima\workorder1\dto\UserVO.java` 的 `role` 字段之后追加：

```java
    private Long tenantId;
```

并在 `fromEntity` 里 `vo.setRole(user.getRole());` 之后追加：

```java
        vo.setTenantId(user.getTenantId());
```

- [ ] **Step 5: 编译验证**

```bash
mvn -q -DskipTests compile
```

期望：`BUILD SUCCESS`。

- [ ] **Step 6: 手动验证登录接口**

```bash
# 1) 平台管理员：不填企业码可登录，token 不含 tenantId
curl -s -X POST http://localhost:8081/api/user/login -H "Content-Type: application/json" \
  -d '{"account":"platform","password":"123456"}'

# 2) 租户用户：填错企业码被拒
curl -s -X POST http://localhost:8081/api/user/login -H "Content-Type: application/json" \
  -d '{"account":"admin","password":"123456","tenantCode":"NOT_EXIST"}'
# 期望：返回"企业不存在"

# 3) 租户用户：填对企业码可登录，返回 user.tenantId=1
curl -s -X POST http://localhost:8081/api/user/login -H "Content-Type: application/json" \
  -d '{"account":"admin","password":"123456","tenantCode":"DEFAULT"}'
```

> 需要先启动应用（`mvn -q spring-boot:run`）。验证后停止应用。

- [ ] **Step 7: 提交**

```bash
git add src/main/java/com/itheima/workorder1/util/JwtUtil.java src/main/java/com/itheima/workorder1/dto/LoginDTO.java src/main/java/com/itheima/workorder1/dto/UserVO.java src/main/java/com/itheima/workorder1/service/impl/UserServiceImpl.java
git commit -m "feat(tenant): JWT 携带 tenantId，登录支持企业码校验"
```

---

## Task 5: AuthenticationFilter 注入/清理 TenantContext

**Files:**
- Modify: `D:\work-order-1\src\main\java\com\itheima\workorder1\config\AuthenticationFilter.java`

**Interfaces:**
- Consumes: `TenantContext`（Task 2）、`User.tenantId`（Task 3）。
- Produces: 每个已认证请求在进入业务代码前 `TenantContext` 已设置为当前用户租户；请求结束（含异常）必被清理。

- [ ] **Step 1: 重构 doFilterInternal——认证成功后设置租户，finally 清理**

将 `D:\work-order-1\src\main\java\com\itheima\workorder1\config\AuthenticationFilter.java` 整个 `doFilterInternal` 方法替换为：

```java
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Long userId = null;

        // 1. Bearer Token — 优先 JWT 自解析，失败则 Redis 查找（UUID token）
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            // 检查黑名单（登出撤销的 token）
            if (Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + token))) {
                log.debug("Token 已被撤销（黑名单中）");
            } else {
                // 先尝试 JWT 解析
                try {
                    userId = jwtUtil.getUserId(token);
                    log.debug("认证来源: JWT Bearer Token, userId={}", userId);
                } catch (Exception e) {
                    // JWT 解析失败，尝试 Redis 查找（旧版 UUID token 兼容）
                    Object cached = redisTemplate.opsForValue().get(TOKEN_PREFIX + token);
                    if (cached != null) {
                        userId = cached instanceof Integer
                                ? ((Integer) cached).longValue()
                                : (Long) cached;
                        log.debug("认证来源: Redis Bearer Token, userId={}", userId);
                    } else {
                        log.debug("Token 无效: JWT 解析失败且 Redis 中未找到");
                    }
                }
            }
        }

        // 2. X-User-Id Header（内部调用 fallback）
        if (userId == null) {
            String userIdHeader = request.getHeader("X-User-Id");
            if (userIdHeader != null) {
                try {
                    userId = Long.valueOf(userIdHeader);
                    log.debug("认证来源: X-User-Id Header, userId={}", userId);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        boolean authenticated = false;
        try {
            if (userId != null) {
                Optional<User> userOpt = userRepository.findById(userId);
                if (userOpt.isPresent()) {
                    User user = userOpt.get();
                    if ("ENABLED".equals(user.getAccountStatus())) {
                        // 注入租户上下文：数据库用户为唯一权威来源
                        TenantContext.setTenantId(user.getTenantId());
                        String role = "ROLE_" + user.getRole();
                        UsernamePasswordAuthenticationToken auth =
                                new UsernamePasswordAuthenticationToken(
                                        userId, null,
                                        Collections.singletonList(new SimpleGrantedAuthority(role)));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                        authenticated = true;
                        log.debug("认证完成: userId={}, role={}, tenantId={}",
                                userId, role, user.getTenantId());
                    } else {
                        log.debug("用户已禁用，拒绝认证: userId={}", userId);
                    }
                }
            }
            chain.doFilter(request, response);
        } finally {
            // 无论成功失败，清理线程租户上下文，防止线程池串号
            TenantContext.clear();
            if (authenticated) {
                SecurityContextHolder.clearContext();
            }
        }
    }
```

2. import 区追加 `import com.itheima.workorder1.config.TenantContext;`（若同包则无需 import——TenantContext 位于 `com.itheima.workorder1.config`，与 `AuthenticationFilter` 同包，**不需要 import**）。

- [ ] **Step 2: 编译并手动验证**

```bash
mvn -q -DskipTests compile
mvn -q spring-boot:run
```

启动后，用 Task 4 Step 6 登录拿到的 `admin`（租户1）token，请求一个租户隔离接口：

```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/user/login -H "Content-Type: application/json" \
  -d '{"account":"admin","password":"123456","tenantCode":"DEFAULT"}' | python -c "import sys,json;print(json.load(sys.stdin)['data']['token'])")
curl -s http://localhost:8081/api/user/engineers -H "Authorization: Bearer $TOKEN"
```

期望：返回 200，只含 `tenant_id=1` 的 ENGINEER 用户（如 `engineer_it`）。若返回空或报错，检查切面日志。

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/itheima/workorder1/config/AuthenticationFilter.java
git commit -m "feat(tenant): 认证过滤器注入并清理 TenantContext"
```

---

## Task 6: 全量实体租户化 + 修复原生 SQL

**Files:**
- Modify（各加 `tenantId` 字段 + `@Filter` 注解）：`D:\work-order-1\src\main\java\com\itheima\workorder1\entity\WorkOrder.java`、`Comment.java`、`WorkOrderHistory.java`、`Notification.java`、`KnowledgeArticle.java`、`KnowledgeAttachment.java`、`KnowledgeLike.java`、`OperationLog.java`、`WorkOrderType.java`、`WorkOrderAttachment.java`、`WorkOrderReport.java`、`Department.java`、`ApprovalAttachment.java`
- Modify（审批模块实体）：`D:\work-order-1\src\main\java\com\itheima\workorder1\approval\entity\ApprovalTemplate.java`、`ApprovalInstance.java`、`ApprovalRecord.java`（`ApprovalNode.java` **不加**）
- Modify（业务模块实体）：`...\approval\business\leave\entity\LeaveRequest.java`、`...\expense\entity\ExpenseReport.java`、`...\expense\entity\ExpenseItem.java`、`...\travel\entity\TravelRequest.java`、`...\overtime\entity\OvertimeRequest.java`、`...\purchase\entity\PurchaseRequest.java`、`...\purchase\entity\PurchaseItem.java`、`...\seal\entity\SealRequest.java`、`...\contract\entity\ContractRequest.java`、`...\announcement\entity\Announcement.java`
- Modify: `D:\work-order-1\src\main\java\com\itheima\workorder1\repository\WorkOrderRepository.java`（两处原生 SQL 改 JPQL）

**Interfaces:**
- Consumes: `@Filter(name="tenantFilter")` 定义（Task 3，注册在 User 上，全局可用）。
- Produces: 所有租户表实体均可被 `tenantFilter` 过滤；原生查询走 JPQL 后同样被过滤。

- [ ] **Step 1: 对每个租户实体做统一的三处修改（机械操作）**

对上面 Files 清单里每个实体类（`ApprovalNode` 除外），执行：

1. import 区追加 `import org.hibernate.annotations.Filter;`
2. 类注解 `@Table(...)` 之后追加一行：
   ```java
   @Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")
   ```
3. 类内任意位置加字段（与现有字段风格一致，放在 `@CreationTimestamp` 字段之前即可）：
   ```java
       /** 租户ID */
       private Long tenantId;
   ```

> 注意：`@FilterDef` **只在 `User` 上声明一次**，其余实体只加 `@Filter`，不要重复声明 `@FilterDef`。

- [ ] **Step 2: 修复 WorkOrderRepository 的两处原生 SQL**

在 `D:\work-order-1\src\main\java\com\itheima\workorder1\repository\WorkOrderRepository.java`：

把这段：

```java
    @Query(value = "SELECT DATE(created_at) AS dt, COUNT(*) AS cnt FROM work_order " +
            "WHERE created_at >= :start GROUP BY DATE(created_at) ORDER BY dt",
            nativeQuery = true)
    List<Object[]> dailyTrend(@Param("start") LocalDateTime start);
```

替换为：

```java
    @Query("SELECT FUNCTION('DATE', w.createdAt) AS dt, COUNT(w) FROM WorkOrder w " +
            "WHERE w.createdAt >= :start GROUP BY FUNCTION('DATE', w.createdAt) ORDER BY dt")
    List<Object[]> dailyTrend(@Param("start") LocalDateTime start);
```

把这段：

```java
    @Query(value = "SELECT DATE(created_at) AS dt, COUNT(*) AS cnt FROM work_order WHERE created_at >= :start AND created_at < :end GROUP BY DATE(created_at) ORDER BY dt", nativeQuery = true)
    List<Object[]> dailyTrendBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
```

替换为：

```java
    @Query("SELECT FUNCTION('DATE', w.createdAt) AS dt, COUNT(w) FROM WorkOrder w " +
            "WHERE w.createdAt >= :start AND w.createdAt < :end " +
            "GROUP BY FUNCTION('DATE', w.createdAt) ORDER BY dt")
    List<Object[]> dailyTrendBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
```

> 原生 SQL 不会被 Hibernate `@Filter` 拦截，改为 JPQL 后自动带租户条件。

- [ ] **Step 3: 全局确认没有漏网的原生 SQL**

```bash
grep -rn "nativeQuery" src/main/java || echo "无原生SQL残留"
```

期望：无输出（`echo` 不触发）。

- [ ] **Step 4: 编译 + 跑隔离测试**

```bash
mvn -q test
```

期望：全部通过。若某实体新增 `@Filter` 后启动报 `Unknown column 'tenant_id'`，说明 V1 漏了该表列——回去补 V1 并重建库。

- [ ] **Step 5: 提交**

```bash
git add src/main/java/com/itheima/workorder1
git commit -m "feat(tenant): 全部租户实体加 tenantId+@Filter，原生 SQL 改 JPQL"
```

---

## Task 7: 端到端隔离测试（验收）

**Files:**
- Create: `D:\work-order-1\src\test\java\com\itheima\workorder1\TenantEndToEndIsolationTest.java`

**Interfaces:**
- Consumes: 前 6 个任务的产物。

- [ ] **Step 1: 写端到端隔离测试（先失败）**

`D:\work-order-1\src\test\java\com\itheima\workorder1\TenantEndToEndIsolationTest.java`：

```java
package com.itheima.workorder1;

import com.itheima.workorder1.config.TenantContext;
import com.itheima.workorder1.entity.KnowledgeArticle;
import com.itheima.workorder1.entity.Tenant;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.entity.WorkOrder;
import com.itheima.workorder1.repository.KnowledgeArticleRepository;
import com.itheima.workorder1.repository.TenantRepository;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.repository.WorkOrderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 端到端隔离验收：user/work_order/knowledge_article 三类租户实体，
 * A 租户上下文下均查不到 B 租户数据；无上下文时两者可见。
 */
@SpringBootTest
class TenantEndToEndIsolationTest {

    @Autowired private TenantRepository tenantRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private WorkOrderRepository workOrderRepository;
    @Autowired private KnowledgeArticleRepository knowledgeArticleRepository;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void workOrderAndKnowledgeAreTenantScoped() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Tenant tenantA = tenantRepository.save(
                Tenant.builder().code("e2eA_" + suffix).name("端到端A").build());
        Tenant tenantB = tenantRepository.save(
                Tenant.builder().code("e2eB_" + suffix).name("端到端B").build());

        User userA = userRepository.save(User.builder()
                .username("e2e_ua_" + suffix).password("x").tenantId(tenantA.getId()).role("USER").build());
        User userB = userRepository.save(User.builder()
                .username("e2e_ub_" + suffix).password("x").tenantId(tenantB.getId()).role("USER").build());

        String woA = "WO-E2E-A-" + suffix;
        String woB = "WO-E2E-B-" + suffix;
        WorkOrder workOrderA = WorkOrder.builder()
                .orderNo(woA).title("A工单").creatorId(userA.getId()).tenantId(tenantA.getId()).build();
        WorkOrder workOrderB = WorkOrder.builder()
                .orderNo(woB).title("B工单").creatorId(userB.getId()).tenantId(tenantB.getId()).build();
        workOrderRepository.save(workOrderA);
        workOrderRepository.save(workOrderB);

        String kaA = "e2e_ka_a_" + suffix;
        String kaB = "e2e_ka_b_" + suffix;
        KnowledgeArticle articleA = KnowledgeArticle.builder()
                .title(kaA).content("A内容").authorId(userA.getId()).tenantId(tenantA.getId()).build();
        KnowledgeArticle articleB = KnowledgeArticle.builder()
                .title(kaB).content("B内容").authorId(userB.getId()).tenantId(tenantB.getId()).build();
        knowledgeArticleRepository.save(articleA);
        knowledgeArticleRepository.save(articleB);

        TenantContext.setTenantId(tenantA.getId());
        assertThat(workOrderRepository.findByOrderNo(woA)).isPresent();
        assertThat(workOrderRepository.findByOrderNo(woB)).isEmpty();
        assertThat(knowledgeArticleRepository.findAll().stream().map(KnowledgeArticle::getTitle))
                .contains(kaA).doesNotContain(kaB);

        TenantContext.setTenantId(tenantB.getId());
        assertThat(workOrderRepository.findByOrderNo(woB)).isPresent();
        assertThat(workOrderRepository.findByOrderNo(woA)).isEmpty();

        TenantContext.clear();
        assertThat(workOrderRepository.findByOrderNo(woA)).isPresent();
        assertThat(workOrderRepository.findByOrderNo(woB)).isPresent();
    }
}
```

> 若 `WorkOrder`/`KnowledgeArticle` 实体有 `@Builder.Default` 或非空字段约束与上面构造不符，编译报错时按实体字段补齐（如 `status="PENDING"`、`priority="MEDIUM"` 等）。

- [ ] **Step 2: 运行测试，确认通过**

```bash
mvn test -Dtest=TenantEndToEndIsolationTest -q
```

期望：通过——A 上下文查不到 B 的工单/知识库，反之亦然，无上下文可见全部。

- [ ] **Step 3: 运行全部测试收尾**

```bash
mvn test -q
```

期望：全部通过。

- [ ] **Step 4: 提交**

```bash
git add src/test/java/com/itheima/workorder1/TenantEndToEndIsolationTest.java
git commit -m "test(tenant): 端到端隔离验收测试"
```

---

## Self-Review 检查结果

- **Spec 覆盖**：Phase 0 四项全部落地——(1) Flyway + tenant_id + 新表 + 回填默认租户 → Task 1；(2) TenantContext + 认证过滤器写租户 + JWT 带 tenantId + 企业码登录 → Task 2/4/5；(3) 自定义隔离层（Hibernate @Filter + AOP 强制）→ Task 3/6；(4) 平台管理员种子 + 隔离测试 → Task 1(V2)/3/7。
- **占位符**：无 TBD/TODO；每处代码均为完整可粘贴实现。
- **类型一致性**：`JwtUtil.generateToken` 三参签名、`TenantContext.getTenantId()`、`@Filter(name="tenantFilter", condition="tenant_id = :tenantId")`、`TenantRepository.findByCode` 在各任务间一致。
- **前置依赖**：测试依赖本地 MySQL（已迁移）+ Redis；若测试环境无 Redis，先启动空密码 Redis 或用 `--spring.profiles.active` 覆盖。
