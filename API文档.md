# 工单管理系统 API

> 返回格式统一为 `Result<T>`: `{ code, message, data }` | 分页返回 `PageResult<T>`: `{ page, size, total, totalPages, records }`

---

## 一、用户 `/api/user`

```
POST   /login              → LoginDTO { account, password }
                           ← { token, user: UserVO }

POST   /logout             ← —

GET    /me                 ← UserVO
PUT    /me                 ← UpdateProfileDTO { email?, phone?, avatar?, department? }

GET    /{id}               ← UserVO

PUT    /change-password    ← ChangePasswordDTO { oldPassword, newPassword, confirmPassword }

GET    /engineers          ← List<UserVO>              (所有启用工程师)

GET    /work-order-types   ← List<WorkOrderTypeVO>      (当前用户可用的工单类型)
```

### UserVO
| 字段 | 类型 |
|------|------|
| id | Long |
| username | String |
| email | String |
| phone | String |
| avatar | String |
| department | String |
| role | `ADMIN` \| `USER` \| `ENGINEER` |
| accountStatus | `ENABLED` \| `DISABLED` |
| createdAt | LocalDateTime |

---

## 二、工单 `/api/work-orders`

```
GET    /                          → ?page,size,status,priority,type,creatorId,assigneeId,keyword
                                  ← PageResult<WorkOrderVO>

POST   /                          ← WorkOrderDTO { title*, content, priority, type, assigneeId }
                                  → WorkOrderVO

GET    /{id}                      ← WorkOrderVO (+ comments[], histories[])

PUT    /{id}                      ← WorkOrderDTO → WorkOrderVO

DELETE /{id}                      ← —

GET    /my                        ← PageResult<WorkOrderVO>         (我创建的)

GET    /assigned                  ← PageResult<WorkOrderVO>         (分配给我的)

GET    /status/{status}           ← PageResult<WorkOrderVO>         (按状态: PENDING/PROCESSING/COMPLETED/CLOSED)

PUT    /{id}/accept               ← —                               (接单)

PUT    /{id}/complete             ← { resolution, remark }            (完成)

PUT    /{id}/reject               ← { resolution, remark }            (驳回)

PUT    /{id}/assign               ← ?assigneeId                      (分配处理人)

PUT    /{id}/status               ← ?status                          (改状态)

PUT    /{id}/rating               ← { rating*:1-5, ratingComment }   (评价)

POST   /{id}/comments             ← { content* } → CommentVO          (留言)

GET    /{id}/attachments           ← List<AttachmentVO>                (附件列表)
POST   /{id}/attachments           ← { fileUrl*, fileName, fileSize }   (添加附件)
DELETE /{id}/attachments/{attId}   ← —                                 (删除附件)
```

### WorkOrderVO
| 字段 | 类型 |
|------|------|
| id, creatorId, assigneeId | Long |
| orderNo, title, content | String |
| creatorName, assigneeName | String |
| status | `PENDING` \| `PROCESSING` \| `COMPLETED` \| `CLOSED` |
| priority | `LOW` \| `MEDIUM` \| `HIGH` \| `URGENT` |
| type | String |
| resolution, ratingComment | String |
| rating | Integer (1-5) |
| ratedAt, completedAt, createdAt, updatedAt | LocalDateTime |
| comments | List\<CommentVO\> (详情时返回) |
| histories | List\<WorkOrderHistoryVO\> (详情时返回) |

### CommentVO
| id | workOrderId | userId | username | content | createdAt |

### WorkOrderHistoryVO
| id | workOrderId | operatorId | operatorName | fromStatus | toStatus | remark | createdAt |

---

## 三、看板 `/api/dashboard`

```
GET    /                          → ?role=USER
                                  ← DashboardVO
```

| 字段 | 类型 | 说明 |
|------|------|------|
| totalOrders | Long | 总数 |
| todayOrders | Long | 今日新增 |
| pendingCount, processingCount, completedCount, closedCount | Long | 各状态数 |
| priorityStats | Map\<String,Long\> | 优先级分布 |
| typeStats | Map\<String,Long\> | 类型分布 |
| dailyTrend | List\<{date, count}\> | 近7天趋势 |
| myProcessingCount, myCompletedCount, myAvgRating | — | **工程师专属** |
| myOrderCount, myUnratedCount | — | **员工专属** |

---

## 四、通知 `/api/notifications`

```
GET    /                          → ?page,size,isRead  → PageResult<NotificationVO>
PUT    /{id}/read                 ← NotificationVO
PUT    /read-all                  ← —
DELETE /{id}                      ← —
```

### NotificationVO
| id | userId | title | content | type | isRead | relatedId | createdAt |

---

## 五、知识库(公开) `/api/knowledge/articles`

```
GET    /                          → ?page,size,category,keyword  → PageResult<KnowledgeArticleVO>
GET    /{id}                      ← KnowledgeArticleVO
GET    /{id}/attachments          ← List<AttachmentVO>
POST   /{id}/like                 ← { liked: boolean }
```

### KnowledgeArticleVO
| 字段 | 类型 |
|------|------|
| id, authorId, viewCount, likeCount | Long |
| title, content, summary | String |
| authorName | String |
| category | `TECH` \| `BIZ` \| `FAQ` \| `GUIDE` |
| status | `DRAFT` \| `PUBLISHED` \| `ARCHIVED` |
| likedByMe | Boolean |
| attachments | List\<AttachmentVO\> |
| createdAt, updatedAt | LocalDateTime |

### AttachmentVO
| id | fileName | fileUrl | fileSize | createdAt |

> 附件上传流程: `POST /api/upload` 拿 URL → `POST /api/work-orders/{id}/attachments` 关联

---

## 六、知识库管理 `/api/admin/knowledge`

```
GET    /                          → ?page,size,category,status  → PageResult<KnowledgeArticleVO>
POST   /                          ← KnowledgeArticleDTO → KnowledgeArticleVO
PUT    /{id}                      ← KnowledgeArticleDTO → KnowledgeArticleVO
DELETE /{id}                      ← —
POST   /{id}/attachments          ← { fileUrl*, fileName, fileSize }
DELETE /{id}/attachments/{attId}  ← —
```

### KnowledgeArticleDTO: `{ title*, content*, summary, category, status }`

---

## 七、文件上传 `/api/upload`

```
POST   /                              → ?file*&dir=common     ← 文件URL字符串
POST   /batch                         → ?files*&dir=common    ← List<URL字符串>
DELETE /                              ← { url }               ← —
```

访问: `http://localhost:8081/uploads/avatar/2026/06/xxx.jpg`

---

## 八、管理员 `/api/admin`

```
GET    /users                     → ?page,size,keyword,role,status  → PageResult<UserVO>
POST   /user/create               ← CreateUserDTO { username*, email*, password*, department, role* }
PUT    /user/{id}                 ← UpdateUserDTO { email*, department, role*, accountStatus* }
DELETE /user/{id}                 ← —
PUT    /user/{id}/toggle-status   ← —
PUT    /user/reset-password       ← { userId*, newPassword* }

GET    /logs                      → ?page,size,module,action,keyword  → PageResult<OperationLogVO>

GET    /work-order-types          ← List<WorkOrderTypeVO>
POST   /work-order-types          ← WorkOrderTypeDTO { name*, description, visibleDept, engineerDept, sortOrder }
PUT    /work-order-types/{id}     ← WorkOrderTypeDTO
DELETE /work-order-types/{id}     ← —
PUT    /work-order-types/{id}/status  ← —

POST   /test-mail                 ← ?email
```

### OperationLogVO
| id | userId | username | action | module | targetId | detail | ipAddress | createdAt |

### WorkOrderTypeVO
| id | name | description | status | visibleDept | engineerDept | sortOrder | createdAt | updatedAt |

---

## 九、AI Agent `/api/ai`

```
POST   /chat                         ← ChatRequest { message* }
                                     → Result<String> (AI 回复)

POST   /chat/stream                  ← ChatRequest { message, conversationId? }
                                     → SSE 流: event:start / chunk / done / error
                                     （推荐前端使用此接口实现聊天）

GET    /conversations/{id}           ← 加载会话历史

DELETE /conversations/{id}           ← 删除会话
```

> **SSE 事件格式：**
> ```
> event:start  data:{"conversationId":"abc123"}     ← 会话 ID（首次自动创建）
> event:chunk  data:处理中...                        ← AI 逐字输出
> event:done   data:{"conversationId":"abc123"}     ← 回复完成
> event:error  data:错误原因                          ← 出错
> ```

> **多轮对话：** 首次请求不传 conversationId，服务端自动创建；后续请求传回即可保持上下文

> ⚠️ 需要登录，AI 根据当前用户身份查询数据
