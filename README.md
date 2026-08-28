# 企协 OfficeHub — 企业协作办公平台

> 多租户 SaaS 化的企业协作办公平台：工单管理 · 模板化审批引擎 · 知识库 · 公告 · 智能 AI 助手「小服」

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-brightgreen)
![Vue](https://img.shields.io/badge/Vue-3-42b883)
![MySQL](https://img.shields.io/badge/MySQL-8-4479a1)
![Redis](https://img.shields.io/badge/Redis-7-red)
![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.0-blueviolet)
![License](https://img.shields.io/badge/License-MIT-green)

---

## 项目简介

一套代码服务多家企业的 **SaaS 办公平台**。每家企业在系统内作为独立**租户**运营，数据完全隔离；平台管理员可统一管理所有企业。

**面向求职展示**：重点打磨两个工程亮点 ——
1. **多租户数据隔离层**：基于 `ThreadLocal + Hibernate @Filter` 的强制隔离机制，配合自动化隔离测试兜底；
2. **Spring AI 深度集成**：接入 DeepSeek 打造企业 AI 助手「小服」，覆盖对话、工单自动分配、审批洞察、报表生成四大场景。

---

## 核心亮点

- 🏢 **多租户 SaaS 架构**：企业可自助注册、邀请成员、开通/停用；`TenantContext` 从 JWT 解析租户，配合 Hibernate `@Filter` 在 **Repository 基类统一启用过滤器**，保证任何查询都不会跨租户漏数据（平台超管旁路可见全量）。
- 🔐 **强制数据隔离 + 测试兜底**：每个业务实体都带 `tenant_id`，隔离性由**端到端集成测试**守护（租户 A 的任何接口都拿不到租户 B 的数据）。
- 🧠 **Spring AI 助手「小服」**：`ChatClient` 流式对话（SSE）、工单自动分配、处理建议、信息补全、审批洞察、周报自动生成，接入 DeepSeek（OpenAI 兼容协议）。
- ⚙️ **模板驱动的审批引擎**：一套引擎支撑 **8 个业务模块**（请假 / 报销 / 出差 / 加班 / 采购 / 用印 / 合同 / 公告），模板可配，改模板不改代码。
- 🔔 **实时通知**：WebSocket 推送 + 邮件通知双通道。
- 🗂 **文档解析**：Apache POI 解析 docx / xlsx，支持知识库附件与 Excel 导入导出。
- 🚀 **工程化**：Flyway 数据库版本迁移、统一响应体、JWT 认证、验证码、操作日志、本地 / OSS 双上传模式、Docker 一键部署。

---

## 技术栈

### 后端
| 分类 | 技术 |
|---|---|
| 框架 | Spring Boot 3.4 · Spring MVC · Spring Security · Spring Data JPA (Hibernate) |
| 认证 | JWT（jjwt 0.12.6）+ 自定义认证过滤器 |
| 数据 | MySQL 8 · Redis（Lettuce）· Flyway 迁移 · AOP |
| AI | Spring AI 1.0.0-M6 · DeepSeek（OpenAI 兼容）· Apache HttpClient 5 |
| 实时 | WebSocket（STOMP）实时通知 |
| 其他 | Apache POI（docx/xlsx）· Lombok · Validation · 邮件（SMTP/SSL） |

### 前端
| 分类 | 技术 |
|---|---|
| 框架 | Vue 3（Composition API）· Vue Router 4 · Pinia |
| UI | Element Plus · SCSS |
| 图表 | ECharts（仪表盘 / 工单报表） |
| 请求 | Axios（统一拦截器、错误处理） |
| 构建 | Vue CLI 5 · Babel · ESLint |

---

## 功能模块

### 工单管理
提交工单 · 我的工单 · 工程师待办/处理 · 工程师工作台 · 服务评价 · 工单类型管理 · 工单报表（ECharts）· 操作历史

### 审批引擎（模板驱动，8 大业务）
| 模块 | 说明 |
|---|---|
| 请假 | 年假/事假/病假申请 |
| 报销 | 费用报销 + 明细 |
| 出差 | 出差申请 |
| 加班 | 加班申请 |
| 采购 | 采购申请 + 明细 |
| 用印 | 公章/合同章用印 |
| 合同 | 合同审批 |
| 公告 | 公告发布审批 |

### 知识库与公告
文章发布/管理 · 附件上传 · 点赞 · 公告管理

### 智能 AI 助手「小服」
- `/api/ai/chat` 智能问答（SSE 流式，会话记忆存 Redis）
- `/api/ai/work-order/auto-assign` 工单自动分配
- `/api/ai/work-order/resolution-suggest` 处理建议
- `/api/ai/work-order/enrich` 工单信息补全
- `/api/ai/approval/insight` 审批洞察
- `/api/ai/report/weekly|generate` 周报 / 报表自动生成（SSE）+ 报告历史

### 组织与系统
用户管理 · 部门管理 · 系统操作日志 · 通知中心 · 文件上传 · 验证码

### 多租户（SaaS 层）
企业注册 · 企业邀请成员（邮件/令牌）· 成员管理 · 平台管理后台（租户列表 / 状态 / 成员数）· 企业管理员后台

---

## 系统架构

```
        ┌──────────────────────────────────────────┐
        │  平台层（SaaS 门面）                        │
        │  企业注册/邀请/成员 · 平台管理后台 · 租户管理  │
        └──────────────────────────────────────────┘
                            │ TenantContext（JWT → ThreadLocal）
        ┌────────────────────▼──────────────────────┐
        │  租户层（业务，tenant_id + Hibernate Filter）│
        │  工单 · 审批(8模块) · 公告 · 知识库 · 报表     │
        │  组织/成员/部门 · 通知(WebSocket) · 上传       │
        └──────────────────────────────────────────┘
                            │
        ┌────────────────────▼──────────────────────┐
        │  AI 能力层（Spring AI + DeepSeek）           │
        │  对话/自动分配/处理建议/审批洞察/报表           │
        └──────────────────────────────────────────┘
```

### 多租户隔离机制

```
请求 → AuthenticationFilter
        ├─ 解析 JWT（含 tenantId）
        ├─ 写入 SecurityContext + TenantContext（ThreadLocal）
        └─ finally 清理（防线程池串号）

查询 → 自定义 SimpleJpaRepository 基类
        ├─ 有租户 → enableFilter("tenantFilter")，WHERE tenant_id = :tenantId
        ├─ 平台管理员（无租户）→ 不启用，可见全量
        └─ 任何 Repository 查询都不会漏
```

### 角色与权限
| 角色 | 说明 | 数据范围 |
|---|---|---|
| PLATFORM_ADMIN | 平台管理员 | 全部租户 |
| ADMIN | 企业管理员 | 本企业 |
| ENGINEER | 工程师（处理工单） | 本企业 |
| USER | 企业员工 | 本企业 |

---

## 多租户改造进度

| 阶段 | 内容 | 状态 |
|---|---|---|
| Phase 0 | 数据层 + 隔离底座：Flyway、TenantContext、Hibernate @Filter、JWT 携带 tenantId | ✅ 完成 |
| Phase 1 | 企业生命周期：注册 / 邀请 / 成员管理 + 平台管理 API | ✅ 完成 |
| Phase 2 | 组织与业务模块租户化收尾（部门、工单类型、8 个审批模块） | 🔄 进行中 |
| Phase 3 | AI 深度租户化：独立知识库上下文、用量统计看板 | 📋 规划 |
| Phase 4 | 平台化扩展：审批模板市场、开放 API（预留） | ⏸ 可选 |

---

## 快速开始

### 环境要求
- JDK 17+ · Maven 3.8+ · Node.js 16+ · MySQL 8 · Redis 7

### 1. 数据库准备
```sql
CREATE DATABASE work_order_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
> 表结构由 Flyway 自动迁移（`src/main/resources/db/migration`），无需手工建表。

### 2. 启动后端
```bash
# 复制配置并填写数据库密码、可选配置 AI 密钥
cp src/main/resources/application.properties.example application.properties
# MySQL 密码（必填）；AI_API_KEY（可选，不配则 AI 功能不可用）
export MYSQL_PASSWORD=你的数据库密码

mvn spring-boot:run
# 服务地址 http://localhost:8081
```

### 3. 启动前端
```bash
npm install
npm run serve
# 开发地址 http://localhost:8080 ，/api 已代理到 8081
```

### 4. 默认账号（种子数据，密码均为 `123456`）
| 账号 | 角色 |
|---|---|
| `admin` | 企业管理员（ADMIN） |
| `engineer_it` / `engineer_ops` / `engineer_dev` / `engineer_pm` | 工程师（ENGINEER） |
| `user_mkt` / `user_hr` / `user_fin` / `user_adm` … | 员工（USER） |

> 多租户场景：调用 `POST /api/tenant/register` 注册新企业，或使用平台管理员账号进入平台管理后台查看全部租户。

---

## 测试

```bash
# 单元 + 集成测试（含多租户隔离验收测试）
mvn test
```

隔离性测试：租户 A 的登录用户对**任何业务接口**的访问，均无法读取租户 B 的数据（工单、知识库等跨租户断言）。

---

## 部署（Docker）

```bash
cd deploy
# 修改 docker-compose.yml 中的 MySQL / Redis 密码后执行
docker-compose up -d
```

- 后端 `deploy/Dockerfile` · 前端 `deploy/Dockerfile.frontend`（Nginx 托管）
- `deploy/nginx.conf` 反向代理 `/api` 到后端服务
- 支持 systemd 托管（`deploy/work-order.service`）与一键脚本（`deploy/deploy.sh` / `deploy/start.bat`）

---

## 项目结构

```
work-order
├── src/main/java/com/itheima/workorder1/
│   ├── WorkOrder1Application.java     # 启动类
│   ├── ai/                            # Spring AI 集成（DeepSeek）
│   │   ├── controller/                #   chat / work-order / approval / report
│   │   ├── service/                   #   业务实现（4 大场景）
│   │   ├── tool/ store/ util/         #   函数工具、会话存储(Redis)、流式工具
│   ├── approval/                      # 模板化审批引擎
│   │   ├── business/                  #   8 个业务模块
│   │   │   └── {leave,expense,travel,overtime,purchase,seal,contract,announcement}/
│   │   │       └── controller / dto / entity / repository / service
│   │   ├── controller/ entity/ repository/ service/   # 引擎核心（模板/实例/审批链）
│   ├── common/                        # Result / PageResult / 全局异常 / 邮件
│   ├── config/                        # SecurityConfig · AuthenticationFilter · TenantContext
│   │                                  # TenantFilterAspect · WebSocket · Redis · CORS · Upload
│   ├── controller/                    # 工单 / 用户 / 部门 / 知识库 / 公告 / 租户 / 平台管理 / 上传 / 验证码
│   ├── dto/ entity/ repository/ service/  # JPA 实体、多租户 Repository 基类、业务逻辑
│   └── util/
├── src/main/resources/
│   ├── db/migration/                  # Flyway 版本化迁移（V1 建表 + V2 种子数据）
│   ├── application.properties(.example)
│   └── static/ templates/
├── src/                               # Vue 3 前端
│   ├── api/                           # ai · approval · workOrder · user · knowledge · dashboard …
│   ├── views/                         # Dashboard / admin / work-order / approval / engineer
│   │                                  # leave / expense / travel / overtime / purchase / seal / contract / announcements
│   ├── router/ store/ components/ layout/ utils/   # 路由(按角色鉴权) · Pinia · 布局
├── deploy/                            # Docker · docker-compose · Nginx · systemd
│   ├── docker-compose.yml             #   MySQL 8 + Redis 7 一键编排
│   ├── Dockerfile / Dockerfile.frontend
│   ├── nginx.conf / deploy.sh / work-order.service
├── docs/                              # 多租户设计文档、面试题整理
├── pom.xml                            # Maven（Spring Boot 3.4 / Java 17）
└── vue.config.js                      # 前端代理 /api → 8081
```

---

## 文档

- [多租户 OA 平台设计文档](docs/superpowers/specs/2026-08-06-multi-tenant-oa-platform-design.md)
- [多租户前端改造说明](docs/superpowers/specs/2026-08-06-multi-tenant-frontend-modifications.md)
- [接口响应规范](API-RESPONSE.md)
- [API 文档](API文档.md)

---

## License

[MIT](LICENSE)
