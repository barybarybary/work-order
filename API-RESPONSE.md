# API 接口返回结构

> Axios 拦截器已剥掉 `Result<T>` 外壳，以下均为 `res.data` 的实际结构。
> 列表接口统一包裹在分页对象中：`{ page, size, total, totalPages, records }`

---

## 1. 审批引擎

### GET /api/approval/pending — 待我审批

```
入参: ?page=0&size=10
返回: PageResult<ApprovalPendingVO>
```

```json
{
  "page": 0, "size": 10, "total": 5, "totalPages": 1,
  "records": [{
    "instanceId": 20,           // 审批实例ID
    "templateId": 5,            // 模板ID
    "templateName": "采购审批",   // 模板名称
    "applicantId": 11,          // 申请人ID
    "applicantName": "user_fin2", // 申请人用户名
    "applicantDepartment": "财务部",
    "title": "采购申请-夏季办公耗材",
    "formData": "{\"category\":\"SUPPLIES\",...}",
    "instanceStatus": "APPROVING",
    "pendingRecordId": 25,      // 当前用户需操作的 record ID
    "myAction": null,           // 待办时为null
    "myComment": null,
    "submittedAt": "2026-08-10T09:00:00",
    "createdAt": "2026-08-10T09:00:00"
  }]
}
```

### GET /api/approval/processed — 我已处理

```
入参: ?page=0&size=10
返回: PageResult<ApprovalPendingVO>  (同上结构)
```

```json
{ "records": [{
    "instanceId": 1,
    "templateName": "请假审批",
    "applicantName": "user_mkt",
    "title": "年假申请-市场部张伟(2026-03-15至2026-03-16，共2.0天)",
    "myAction": "APPROVE",       // APPROVE/REJECT/RETURN/DELEGATE
    "myComment": "同意，安排好工作交接。",
    "instanceStatus": "APPROVED",
    "createdAt": "2026-03-10T09:00:00"
}]}
```

### GET /api/approval/instances — 我的申请

```
入参: ?page=0&size=10&status=APPROVING
返回: PageResult<ApprovalInstanceVO>
```

```json
{ "records": [{
    "id": 6,                     // 实例ID
    "templateId": 1,
    "templateName": "请假审批",
    "applicantId": 11,
    "applicantName": "user_fin2",
    "applicantDepartment": "财务部",
    "title": "病假申请-财务部陈敏",
    "formData": "{...}",
    "status": "APPROVING",       // DRAFT/APPROVING/APPROVED/REJECTED/WITHDRAWN
    "currentNodeOrder": 1,
    "records": [],               // 审批记录列表
    "submittedAt": "2026-08-02T09:00:00",
    "completedAt": null,
    "createdAt": "2026-08-02T09:00:00",
    "updatedAt": "2026-08-02T09:00:00"
}]}
```

### GET /api/approval/instances/{id} — 审批详情

```json
{
  "id": 6,
  "templateName": "请假审批",
  "applicantName": "user_fin2",
  "applicantDepartment": "财务部",
  "title": "病假申请-财务部陈敏",
  "status": "APPROVING",
  "currentNodeOrder": 1,
  "records": [{
    "id": 22,
    "instanceId": 6,
    "nodeOrder": 1,
    "approverId": 1,
    "approverName": "admin",
    "action": null,              // null=待处理, APPROVE/REJECT/RETURN/DELEGATE
    "comment": null,
    "createdAt": "2026-08-02T09:00:00"
  }],
  "createdAt": "2026-08-02T09:00:00"
}
```

### PUT /api/approval/records/{id}/approve — 审批通过

```
入参 body: { "comment": "同意" }
返回: ApprovalRecordVO
```

### PUT /api/approval/records/{id}/reject — 审批驳回

```
入参 body: { "comment": "理由不充分" }
返回: ApprovalRecordVO
```

---

## 2. 请假 Leave

### GET /api/leave/requests — 我的请假列表

```
入参: ?page=0&size=10
返回: PageResult<LeaveRequestVO>
```

```json
{ "records": [{
    "id": 1,
    "approvalInstanceId": 1,
    "applicantId": 6,
    "applicantName": "user_mkt",
    "applicantDepartment": "市场部",
    "leaveType": "ANNUAL",        // SICK/PERSONAL/ANNUAL/MARRIAGE/MATERNITY/OTHER
    "startDate": "2026-03-15",
    "endDate": "2026-03-16",
    "days": 2.0,
    "reason": "年假休息",
    "status": "APPROVED",         // 从审批实例冗余
    "approval": null,             // 列表时不加载，详情时有值
    "createdAt": "2026-03-10T09:00:00"
}]}
```

### GET /api/leave/requests/{id} — 请假详情

```json
{
  "id": 1,
  "applicantName": "user_mkt",
  "leaveType": "ANNUAL",
  "startDate": "2026-03-15",
  "endDate": "2026-03-16",
  "days": 2.0,
  "reason": "年假休息",
  "status": "APPROVED",
  "approval": {                   // 详情时加载完整审批进度
    "id": 1,
    "status": "APPROVED",
    "records": [{ "approverName": "admin", "action": "APPROVE", "comment": "同意", "createdAt": "..." }]
  },
  "createdAt": "2026-03-10T09:00:00"
}
```

### POST /api/leave/requests — 提交请假

```
入参 body: {
  "leaveType": "ANNUAL",
  "startDate": "2026-07-20",
  "endDate": "2026-07-22",
  "days": 3.0,
  "reason": "...",
  "templateId": 1
}
返回: LeaveRequestVO (含 approval)
```

---

## 3. 报销 Expense

### GET /api/expense/reports — 我的报销列表

```json
{ "records": [{
    "id": 1,
    "approvalInstanceId": 7,
    "applicantId": 6,
    "applicantName": "user_mkt",
    "category": "TRAVEL",         // TRAVEL/OFFICE/ENTERTAIN/TRANSPORT/OTHER
    "totalAmount": 2850.00,
    "description": "3月深圳客户拜访差旅费",
    "status": "APPROVED",
    "items": null,                // 列表时null，详情时加载
    "approval": null,
    "createdAt": "2026-03-20T14:00:00"
}]}
```

### GET /api/expense/reports/{id} — 报销详情

```json
{
  "id": 1,
  "applicantName": "user_mkt",
  "category": "TRAVEL",
  "totalAmount": 2850.00,
  "description": "...",
  "status": "APPROVED",
  "items": [
    { "id": 1, "reportId": 1, "itemName": "深圳往返高铁", "amount": 1200.00, "receiptUrl": null }
  ],
  "approval": { "id": 7, "status": "APPROVED", "records": [...] },
  "createdAt": "..."
}
```

---

## 4. 出差 Travel

### GET /api/travel/requests — 我的出差列表

```json
{ "records": [{
    "id": 1,
    "applicantName": "user_mkt",
    "destination": "深圳",
    "startDate": "2026-03-10",
    "endDate": "2026-03-11",
    "days": 2.0,
    "budget": 3000.00,
    "reason": "拜访华南区重点客户",
    "status": "APPROVED",
    "createdAt": "2026-03-05T09:00:00"
}]}
```

---

## 5. 加班 Overtime

### GET /api/overtime/requests — 我的加班列表

```json
{ "records": [{
    "id": 1,
    "applicantName": "engineer_dev",
    "overtimeDate": "2026-03-18",
    "startTime": "18:00",
    "endTime": "21:00",
    "hours": 3.0,
    "reason": "紧急修复线上Bug",
    "status": "APPROVED",
    "createdAt": "2026-03-18T16:00:00"
}]}
```

---

## 6. 采购 Purchase

### GET /api/purchase/requests — 我的采购列表

```json
{ "records": [{
    "id": 1,
    "applicantName": "engineer_it",
    "category": "EQUIPMENT",      // EQUIPMENT/SOFTWARE/SUPPLIES/SERVICE/OTHER
    "totalAmount": 4800.00,
    "description": "IT测试交换机采购",
    "status": "APPROVED",
    "items": null,
    "createdAt": "2026-04-01T09:00:00"
}]}
```

---

## 7. 用章 Seal

### GET /api/seal/requests — 我的用章列表

```json
{ "records": [{
    "id": 1,
    "applicantName": "user_mkt",
    "sealType": "CONTRACT",       // OFFICIAL/CONTRACT/FINANCE/LEGAL
    "purpose": "签订深圳客户年度框架协议",
    "fileName": "深圳XX公司年度框架协议",
    "copies": 2,
    "remark": "双方各执一份",
    "status": "APPROVED",
    "createdAt": "2026-03-08T10:00:00"
}]}
```

---

## 8. 公告 Announcement

### GET /api/announcements/published — 已发布公告列表

```json
{ "records": [{
    "id": 1,
    "publisherId": 1,
    "publisherName": "admin",
    "title": "关于2026年Q1季度绩效考核的通知",
    "content": "各部门负责人：...",
    "status": "PUBLISHED",        // DRAFT/PENDING_APPROVAL/PUBLISHED/ARCHIVED
    "isTop": true,
    "publishedAt": "2026-03-20T09:00:00",
    "createdAt": "2026-03-20T09:00:00"
}]}
```

---

## 9. 工单 WorkOrder

### GET /api/work-orders/my — 我的工单列表

```json
{ "records": [{
    "id": 1,
    "orderNo": "WO20260618001",
    "title": "市场部电脑频繁蓝屏",
    "content": "...",
    "status": "PENDING",          // PENDING/PROCESSING/COMPLETED/CLOSED
    "priority": "URGENT",         // LOW/MEDIUM/HIGH/URGENT
    "type": "活动IT支持",
    "creatorId": 6,
    "creatorName": "user_mkt",
    "assigneeId": 5,
    "assigneeName": "engineer_pm",
    "resolution": null,
    "rating": null,
    "ratingComment": null,
    "ratedAt": null,
    "completedAt": null,
    "comments": null,             // 列表时为null
    "histories": null,
    "attachments": null,
    "createdAt": "2026-06-18T09:00:00"
}]}
```

### GET /api/work-orders/{id} — 工单详情

```json
{
  "id": 7,
  "orderNo": "WO20260618007",
  "title": "财务部新电脑安装办公软件",
  "status": "COMPLETED",
  "comments": [{ "id": 1, "userId": 8, "userName": "user_fin", "content": "...", "createdAt": "..." }],
  "histories": [{ "id": 1, "fromStatus": null, "toStatus": "PENDING", "remark": "提交工单", "createdAt": "..." }],
  "attachments": [{ "id": 1, "fileName": "安装清单.xlsx", "fileUrl": "/uploads/...", "fileSize": 102400 }]
}
```

---

## 10. 考勤 Attendance

### GET /api/attendance/my — 我的考勤记录

```
入参: ?page=0&size=10
返回: PageResult<AttendanceRecordVO>
```

```json
{ "records": [{
    "id": 1,
    "userId": 1,
    "userName": "admin",
    "attendanceDate": "2026-03-03",
    "clockInTime": "2026-03-03T08:55:00",
    "clockOutTime": "2026-03-03T18:10:00",
    "status": "NORMAL",           // NORMAL/LATE/EARLY/ABSENT/OVERTIME/LEAVE
    "leaveRequestId": null,
    "remark": null,
    "createdAt": "2026-03-03T08:55:00"
}]}
```

---

## 11. 会议 Meeting

### GET /api/meetings — 会议列表

```json
{ "records": [{
    "id": 1,
    "roomId": 1,
    "roomName": "大会议室A",
    "title": "Q1业绩复盘会",
    "organizerId": 1,
    "organizerName": "admin",
    "startTime": "2026-03-25T09:00:00",
    "endTime": "2026-03-25T12:00:00",
    "status": "COMPLETED",        // BOOKED/CANCELLED/COMPLETED
    "description": "回顾Q1各部门业绩",
    "participants": "[1,5,6,7,8,9,10,11]",
    "createdAt": "2026-03-20T10:00:00"
}]}
```

---

## 12. 日程 Schedule

### GET /api/schedules — 日程列表

```json
{ "records": [{
    "id": 1,
    "userId": 1,
    "userName": "admin",
    "title": "Q1董事会汇报",
    "content": "准备Q1财务数据和业务报告",
    "startTime": "2026-03-28T08:00:00",
    "endTime": "2026-03-28T18:00:00",
    "allDay": true,
    "color": "#ff4d4f",
    "category": "MEETING",        // MEETING/TASK/REMINDER/PERSONAL
    "createdAt": "2026-03-25T09:00:00"
}]}
```

---

## 13. 通知 Notification

### GET /api/notifications — 通知列表

```json
{ "records": [{
    "id": 1,
    "userId": 1,
    "title": "新工单分配",
    "content": "工单【xxx】已分配给您",
    "type": "ORDER_ASSIGNED",
    "isRead": false,
    "relatedId": 13,
    "createdAt": "2026-03-05T09:30:00"
}]}
```

---

## 14. 用户 User

### GET /api/user/me — 当前用户信息

```json
{
  "id": 1,
  "username": "admin",
  "email": "admin@company.com",
  "department": "管理层",
  "departmentId": 1,
  "role": "ADMIN",
  "accountStatus": "ENABLED",
  "phone": "13800000000",
  "avatar": null,
  "createdAt": "2026-06-18T00:00:00"
}
```

---

## 响应包装说明

后端返回: `Result<T>` → `{ "code": 200, "message": "...", "data": T }`
Axios 拦截器返回: 只取 `data` 字段 → 前端收到的就是上面的结构

列表接口 `T = PageResult<V>`:
```json
{ "page": 0, "size": 10, "total": 50, "totalPages": 5, "records": [...] }
```

详情接口 `T = VO`:
```json
{ "id": 1, "field1": "...", "field2": "..." }
```
