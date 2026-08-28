# 前端改造文档 —— 多租户 Phase 0 配套 + Phase 1 SaaS 门面

> 日期：2026-08-06
> 前置：后端 Phase 0（隔离底座）已完成——登录新增**企业码**、JWT 携带 `tenantId`、用户响应新增 `tenantId` 字段、新增 **`PLATFORM_ADMIN`** 角色、后端 `POST /api/tenant/register` 等租户接口待建（Phase 1）。
> 本文档分两部分：**A. 现在不改前端就登录不了/菜单错乱**；**B. Phase 1 做 SaaS 门面时新增的文件**。

---

## A. 立即要改的（对接 Phase 0 后端契约）

### A1. 登录页加企业码 —— `src/views/Login.vue`

现状（`Login.vue:240-245`）登录只提交 `account/password/captcha`，没传企业码 → 租户用户登录会被后端拒绝（后端校验"该账号不属于该企业"）。

改法：
1. 在 `<el-form-item prop="username">`（`Login.vue:86`）**之前**加一个企业码输入项：

```html
<el-form-item prop="tenantCode">
  <el-input
    v-model="loginForm.tenantCode"
    placeholder="企业码（企业成员必填，平台管理员可留空）"
    size="large"
    :prefix-icon="OfficeBuilding"
    @keyup.enter="handleLogin"
  />
</el-form-item>
```

2. `loginForm`（`Login.vue:171`）加字段：`tenantCode: ''`。
3. `formRules` 里 tenantCode 不做必填（平台管理员留空）。
4. `handleLogin` 提交（`Login.vue:240-245`）加 `tenantCode: loginForm.tenantCode`：

```js
const data = await login({
  account: loginForm.username,
  password: loginForm.password,
  tenantCode: loginForm.tenantCode || undefined,
  captchaKey: loginForm.captchaKey,
  captchaCode: loginForm.captchaCode
})
```

5. 图标 `OfficeBuilding` 从 `@element-plus/icons-vue` 引入（`Login.vue:155`）。
6. 在表单下方加「**注册企业**」入口（Phase 1 的注册页做好前，可先跳提示）：

```html
<div class="register-entry">
  还没有企业？<a @click.prevent="router.push('/register')">注册企业</a>
</div>
```

### A2. 角色字典加 PLATFORM_ADMIN —— `src/utils/dict.js`

现状 `dict.js:104-108` 的 `ROLE_TYPE` 只有 ADMIN/ENGINEER/USER。新增：

```js
export const ROLE_TYPE = {
  ADMIN: 'ADMIN',
  ENGINEER: 'ENGINEER',
  USER: 'USER',
  PLATFORM_ADMIN: 'PLATFORM_ADMIN'
}
```

`ROLE_TYPE_MAP`（`dict.js:110`）加一项：

```js
  [ROLE_TYPE.PLATFORM_ADMIN]: {
    label: '平台管理员',
    tier: '平台',
    description: '平台运营方 - 管理所有入驻企业',
    departments: [],
    color: '#722ed1'
  }
```

### A3. 菜单按角色生成加 PLATFORM_ADMIN —— `src/store/user.js`

现状 `getMenusByRole`（`user.js:108-169`）只有 ADMIN/ENGINEER/USER 三档，`PLATFORM_ADMIN` 会落到 `return menus[role] || []` → 平台管理员登录后**菜单空白**。

在 `getMenusByRole` 里加一档（平台管理员入口，指向 Phase 1 的平台管理页）：

```js
      // PLATFORM_ADMIN - 平台管理
      'PLATFORM_ADMIN': [
        { path: '/platform/tenants', name: '企业列表', icon: 'office-building' },
        { path: '/platform/usage', name: '平台用量', icon: 'data-analysis' },
        { path: '/profile', name: '个人中心', icon: 'user' }
      ],
```

同时确认 `login()`/`initFromStorage()` 里 `normalizeUser` 保留了 `tenantId`——当前 `{ ...userInfo }` 全量展开，已保留，无需改。

### A4. 路由加平台管理区 —— `src/router/index.js`

现状路由守卫（`router/index.js:230-234`）按 `meta.roles` 判断，`PLATFORM_ADMIN` 不在任何路由的 roles 里 → 平台管理员只能进 Dashboard，进不了管理页。

Phase 1 页面建好后，在 `children` 里追加（角色含 `PLATFORM_ADMIN`）：

```js
      // ========== 平台管理（PLATFORM_ADMIN） ==========
      {
        path: 'platform/tenants',
        name: 'PlatformTenants',
        component: () => import('@/views/platform/TenantList.vue'),
        meta: { roles: [ROLE_TYPE.PLATFORM_ADMIN] }
      },
      {
        path: 'platform/tenants/:id',
        name: 'PlatformTenantDetail',
        component: () => import('@/views/platform/TenantDetail.vue'),
        meta: { roles: [ROLE_TYPE.PLATFORM_ADMIN] }
      },
      {
        path: 'platform/usage',
        name: 'PlatformUsage',
        component: () => import('@/views/platform/UsageDashboard.vue'),
        meta: { roles: [ROLE_TYPE.PLATFORM_ADMIN] }
      },
```

### A5. API 层（`src/api/user.js`、`src/api/api.js`）——无需改动

- `login(data)`（`user.js:8`）直接透传 payload，企业码已由 A1 塞进 `data`。
- axios 拦截器（`api.js`）已在 401 时登出跳登录，兼容。

---

## B. Phase 1 新增的（SaaS 门面）

> 后端对应接口规划见设计文档 `docs/superpowers/specs/2026-08-06-multi-tenant-oa-platform-design.md` Phase 1。
> 以下为前端需新增的文件与职责。

### B1. 企业注册 —— `src/views/register/RegisterOrg.vue`（新）

- 公开页（不走 MainLayout，路由 `meta: { requiresAuth: false }`）。
- 表单：企业名称、企业码（可选，自动生成）、管理员账号、密码、确认密码。
- 提交：`POST /api/tenant/register` → 成功跳登录页提示"企业注册成功，请登录"。
- 路由：`/register`。

### B2. 平台 API 模块 —— `src/api/tenant.js`（新）

```js
export function registerOrg(data) { return service.post('/tenant/register', data) }      // 公开
export function getTenantList(params) { return service.get('/platform/tenants', { params }) }
export function getTenantDetail(id) { return service.get(`/platform/tenants/${id}`) }
export function toggleTenantStatus(id) { return service.put(`/platform/tenants/${id}/toggle-status`) }
export function inviteMember(data) { return service.post('/tenant/invite', data) }        // 企业管理员
export function getMembers(params) { return service.get('/tenant/members', { params }) }
export function getUsage(params) { return service.get('/usage', { params }) }
```

### B3. 平台管理端页面（3 个，`src/views/platform/`）

| 文件 | 职责 |
|---|---|
| `TenantList.vue` | 企业列表：企业码/名称/状态/成员数/AI 调用/入驻时间；停用/开通 |
| `TenantDetail.vue` | 单企业详情：成员列表、用量、业务数据入口 |
| `UsageDashboard.vue` | 平台 AI 用量总览（按企业聚合） |

### B4. 企业管理端页面（4 个，`src/views/org/`）

| 文件 | 职责 |
|---|---|
| `MemberManage.vue` | 本企业成员列表/编辑/停用/改角色 |
| `InviteMember.vue` | 邀请成员（邮箱 + 角色 + 过期时间） |
| `OrgSettings.vue` | 企业名称/企业码展示、套餐（预留） |
| `AiUsage.vue` | 本企业 AI 用量（按用户/功能） |

这些页面的入口加进 `getMenusByRole` 的 `ADMIN` 档（企业管理员仍是 `ADMIN` 角色，靠 `tenant_id` 限定数据范围）。

### B5. 布局与菜单 —— `src/layout/MainLayout.vue`

- 顶部加"当前企业"标识：登录后展示 `userStore.user.tenantName` 或企业码（`tenantId` 已在响应里）。
- 平台管理员渲染 A3 的平台菜单；企业管理员渲染含"企业管理"入口的 ADMIN 菜单。

---

## C. 改动文件总清单

### 立即改（A 部分）

| 文件 | 改什么 | 工作量 |
|---|---|---|
| `src/views/Login.vue` | 加企业码输入 + 提交 tenantCode + 注册入口 | 小 |
| `src/utils/dict.js` | ROLE_TYPE/MAP 加 `PLATFORM_ADMIN` | 极小 |
| `src/store/user.js` | `getMenusByRole` 加 `PLATFORM_ADMIN` 档 | 极小 |
| `src/router/index.js` | 加 `/platform/*` 路由（页面就绪后生效） | 小 |

### Phase 1 新增（B 部分）

| 文件 | 职责 | 工作量 |
|---|---|---|
| `src/views/register/RegisterOrg.vue` | 企业注册 | 中 |
| `src/api/tenant.js` | 租户/成员/用量 API | 小 |
| `src/views/platform/TenantList.vue` | 平台-企业列表 | 中 |
| `src/views/platform/TenantDetail.vue` | 平台-企业详情 | 中 |
| `src/views/platform/UsageDashboard.vue` | 平台-用量总览 | 中 |
| `src/views/org/MemberManage.vue` | 企业-成员管理 | 中 |
| `src/views/org/InviteMember.vue` | 企业-邀请成员 | 中 |
| `src/views/org/OrgSettings.vue` | 企业-组织设置 | 小 |
| `src/views/org/AiUsage.vue` | 企业-AI 用量 | 中 |

---

## D. 注意事项

1. **后端接口契约**：`POST /api/user/login` 的 `tenantCode` 可选；平台管理员（`PLATFORM_ADMIN`）登录**不传**企业码，企业成员传。响应的 `user.tenantId` 为 `null` 即平台管理员。
2. **401 处理**：`src/api/api.js` 已有 401 → 清 token → 跳登录，多租户下保持不变即可。
3. **调试日志清理**：`src/api/api.js:27`、`src/store/user.js:40/50`、`src/api/api.js:41` 等处有 `[DEBUG-H1/H3/H4]` 的 `console.log/error`，上线前建议移除。
4. **本地记住企业码**：登录成功后可像"记住用户名"一样把 `tenantCode` 存入 `localStorage`，下次登录自动回填。
5. **菜单基于角色，不基于租户**：租户隔离靠后端 `tenant_id` 保证，前端只需按角色出菜单，不需要按企业区分页面。
