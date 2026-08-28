# 企协 OfficeHub — 多租户 OA 云平台改造设计

> 日期：2026-08-06
> 项目定位：求职练手项目，重点展示 **多租户 SaaS 架构 + Spring AI 深度集成**
> 目标：把现有的单企业 OA（工单/审批/公告/知识库 + AI）改造成**多租户 SaaS 平台**，多家企业各自独立使用，AI 深度租户化。

---

## 1. 背景与目标

### 1.1 现状
- 单体应用：Spring Boot 3.4 + Vue 3 + MySQL + Redis，单租户，无任何企业/租户概念
- 审批引擎已模板驱动（8 个业务模块共享引擎），AI 集中在 `ai/` 包（4 个 ChatClient + Agent 工具）
- `user.department` 是普通字符串，`department` 表与用户未关联
- 无数据库迁移工具（`init.sql` 每次启动重建），存在 3 张表有实体但无建表语句的隐患

### 1.2 目标形态
- **一套代码服务无数家企业**，企业可自助注册、开通、停用
- 每家企业（租户）数据完全隔离：工单、审批、公告、知识库、AI
- 三种角色：**平台管理员**（管所有租户）/ **企业管理员**（管本企业）/ **企业员工**（用 OA + AI）
- AI 深度租户化：每企业独立知识库、独立 AI 上下文、AI 用量统计

### 1.3 成功标准
- 两家企业各自注册后，登录只能看到本企业数据（有自动化隔离测试兜底）
- AI 助手"小服"只回答本企业知识库内容，不泄露其它企业数据
- 平台管理员后台能查看所有企业列表、状态、成员数、AI 用量

---

## 2. 总体架构

```
        ┌──────────────────────────────────────┐
        │  平台层（新增）                        │
        │  企业注册/开通/停用 · 平台管理后台      │
        │  租户配额/AI 用量统计 · 套餐（预留）     │
        └──────────────────────────────────────┘
                          │ TenantContext（从 JWT 解析租户）
        ┌──────────────────▼───────────────────┐
        │  租户层（现有 OA，加 tenant_id + 隔离） │
        │  工单 · 审批(8模块) · 公告 · 知识库    │
        │  报表 · 组织/成员/部门                 │
        └──────────────────────────────────────┘
                          │
        ┌──────────────────▼───────────────────┐
        │  AI 能力层（现有 ai/，数据来源租户化）   │
        │  每企业独立知识库 · AI 上下文 · 用量日志 │
        │  对话/自动分配/审批洞察/报表            │
        └──────────────────────────────────────┘
        ┌──────────────────────────────────────┐
        │  公共底座（基本不变）                   │
        │  JWT · 上传 · 通知 · WebSocket · 邮箱   │
        └──────────────────────────────────────┘
```

---

## 3. 数据模型改动

### 3.1 新增表

**tenant（企业/租户）**
| 字段 | 说明 |
|---|---|
| id | 主键 |
| code | 企业码（唯一短码，登录用） |
| name | 企业名称 |
| status | ACTIVE / SUSPENDED |
| package_level | 套餐等级（预留，默认 FREE） |
| ai_quota | AI 配额（预留，可空） |
| created_at / updated_at | 时间戳 |

**invite（成员邀请）**
| 字段 | 说明 |
|---|---|
| id | 主键 |
| tenant_id | 目标租户 |
| email | 被邀请人邮箱 |
| token | 邀请令牌（唯一） |
| role | 授予角色 |
| status | PENDING / ACCEPTED / EXPIRED |
| expires_at | 过期时间 |

**ai_usage_log（AI 用量日志）**
| 字段 | 说明 |
|---|---|
| id | 主键 |
| tenant_id | 租户 |
| user_id | 调用者 |
| feature | chat / auto-assign / insight / report |
| model | 模型名 |
| prompt_tokens / completion_tokens | token 数 |
| created_at | 时间戳 |

### 3.2 修改表

- `user` 加 `tenant_id`（BIGINT，可空；NULL/0 = 平台管理员）
- 所有业务表加 `tenant_id`：`work_order`、`knowledge_article`、`department`、`work_order_type`、`approval_template`、`approval_instance`、`approval_record`、`announcement`、`leave_request`、`expense_report`、`travel_request`、`overtime_request`、`purchase_request`、`seal_request`、`contract_request`、`work_order_report`，及其子表（`comment`、`work_order_history`、`work_order_attachment`、`approval_attachment`、`expense_item`、`purchase_item` 等）
- 审批引擎节点表 `approval_node` 通过 `approval_template_id` 继承租户，可不加列

### 3.3 迁移工具
- **引入 Flyway** 替代 `init.sql` 自动重建
- 首个迁移版本：建 tenant/invite/ai_usage_log 表 + 为现有表加 `tenant_id` 列 + 为既有数据回填默认租户（迁移现有库为 1 号租户）
- 顺带修复 `department`、`contract_request`、`work_order_report` 三张表缺失建表语句的问题

---

## 4. 核心技术决策：数据隔离层（项目亮点）

### 4.1 TenantContext
- `ThreadLocal<Long>` 持有当前请求的 `tenantId`
- `AuthenticationFilter` 解析 JWT 后写入；`finally` 中清理（防线程池串号）
- 平台管理员请求 `tenantId = null` → 隔离层放行（超管可见全部）

### 4.2 强制隔离机制（决定：方案 A）
- **方案 A（采用）：Hibernate `@Filter` + 自定义 Repository 基类**
  - 实体加 `@FilterDef(name="tenantFilter", ...)` + `@Filter(name="tenantFilter", condition="tenant_id = :tenantId")`
  - 自定义 `SimpleJpaRepository` 基类在每次查询前 `enableFilter`，保证**任何查询都不会漏**
  - 平台管理员（无租户）不启用过滤器 → 可查全量
- 方案 B（备选，未采用）：Hibernate 6 `@TenantId`（Spring Boot 3.4 自带 Hibernate 6.6）——官方共享库鉴别的做法，但超管旁路较绕，故不选

### 4.3 隔离性测试（强制要求）
- 每期必须有集成测试：租户 A 的用户**任何接口**都拿不到租户 B 的数据
- 测试是隔离性的"安全网"，也是简历上可写的工程亮点

---

## 5. 登录与安全改造

- 登录页增加**企业码**输入（或企业名选择）
- JWT claims 增加 `tenantId`；`AuthenticationFilter` 同时写 SecurityContext 与 TenantContext
- 新增角色 `PLATFORM_ADMIN`（平台管理员），与现有 `ADMIN/USER/ENGINEER` 并存
- 企业管理员仍用 `ADMIN`，但数据范围被 tenant_id 限定

---

## 6. 分期实施路线

### Phase 0 — 数据层 + 隔离底座（最重要，先立住）
- 引入 Flyway，首版迁移建新表 + 加 tenant_id + 回填默认租户
- TenantContext + AuthenticationFilter + 自定义 Repository 基类（Hibernate Filter）
- JWT 带 tenantId，登录支持企业码
- 种子平台管理员
- **验收**：隔离性集成测试通过（A 租户查不到 B 租户）

### Phase 1 — 企业生命周期（SaaS 门面）
- 公开注册接口：`POST /api/tenant/register` → 建租户 + 建管理员
- 邀请流程：`POST /api/tenant/invite` → 发邮件/邀请码 → 接受加入
- 成员管理：列表 / 停用 / 改角色
- 平台管理后台 API + 前端页：租户列表 / 状态 / 成员数 / 用量
- 企业管理员 API + 前端页：成员 / 邀请 / 组织设置
- **验收**：注册企业 → 管理员登录 → 邀请成员 → 成员只能看本企业数据

### Phase 2 — 组织与业务模块租户化收尾
- 部门租户化：注册时默认建部门，企业管理员可维护
- `work_order_type` 可见性按租户隔离
- 验证 8 个审批模块在隔离下全部正常
- **验收**：两家企业完全独立（含部门、审批模板、工单类型）

### Phase 3 — AI 深度租户化（项目卖点）
- 知识库已是租户隔离（Phase 0 加列）→ `AgentTools` 所有查询从 `TenantContext` 取租户
- `ConversationStore` 的 Redis key 加租户前缀：`conv:{tenantId}:{conversationId}`
- AI 上下文构建注入本企业信息（企业名、部门、成员统计）
- `ai_usage_log` 落地 + 每企业用量看板
- **验收**：同一问题在两个企业各自回答且只用本企业数据；用量统计准确

### Phase 4 — 平台化扩展（预留/可选）
- 审批模板市场：模板按租户复制/订阅（呼应模板驱动引擎）
- 开放 API / 套餐配额字段（仅留口子，不实现）
- 可选，不阻塞主线

---

## 7. 前端改造

- **登录页**：加企业码输入 + 「注册企业」入口
- **新增公开页**：企业注册（公司名 + 管理员账号）
- **新增平台管理端**：租户列表 / 租户详情 / 用量看板（仅 PLATFORM_ADMIN 可见）
- **新增企业管理端**：成员管理 / 邀请成员 / 部门维护 / AI 用量（仅本企业 ADMIN）
- 路由按角色扩展；业务页面（工单/审批/知识库/AI）**基本不动**

---

## 8. 部署

- 维持单 MySQL（共享库），docker-compose / systemd 配置基本不变
- 环境变量新增：平台管理员初始化账号、邀请邮件开关

---

## 9. 风险与权衡

| 风险 | 缓解 |
|---|---|
| 漏写 tenant_id 导致数据泄露 | Hibernate Filter 强制 + 每期隔离测试 |
| 迁移现有数据 | Flyway 首版回填默认租户（1 号租户） |
| `user.department` 字符串改 FK 工作量大 | MVP 保留字符串，仅做租户内隔离，列为后续优化 |
| 超管旁路复杂度 | 平台管理员独立角色，隔离层显式放行 |

---

## 10. 非目标（YAGNI）

- 计费/支付/自动续费（仅留 `package_level`、`ai_quota` 字段）
- 每租户独立 Schema / 独立数据库（数据量未到）
- 多区域部署、水平扩展（单体足够）

---

## 11. 分阶段落地顺序建议

> **Phase 0 → 1 → 2** 是"平台底座"，**Phase 3** 是"AI 卖点"，**Phase 4** 可选。
> 求职简历主推：Phase 0 的隔离层 + Phase 3 的 AI 租户化。
