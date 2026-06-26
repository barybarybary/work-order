package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.*;
import com.itheima.workorder1.entity.*;
import com.itheima.workorder1.repository.*;
import com.itheima.workorder1.service.OperationLogService;
import com.itheima.workorder1.service.WorkOrderService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 工单 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderServiceImpl implements WorkOrderService {

    private final WorkOrderRepository workOrderRepository;
    private final CommentRepository commentRepository;
    private final WorkOrderHistoryRepository historyRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final WorkOrderTypeRepository workOrderTypeRepository;
    private final OperationLogService operationLogService;
    private final WorkOrderAttachmentRepository attachmentRepository;

    @Override
    @Transactional
    public WorkOrderVO create(WorkOrderDTO dto, Long creatorId) {
        // 1. 尝试自动分配工程师
        Long autoAssigneeId = tryAutoAssign(dto.getType(), creatorId);

        WorkOrder order = WorkOrder.builder()
                .orderNo(generateOrderNo())
                .title(dto.getTitle())
                .content(dto.getContent())
                .priority(dto.getPriority() != null ? dto.getPriority() : "MEDIUM")
                .type(dto.getType())
                .status(autoAssigneeId != null ? "PROCESSING" : "PENDING")
                .creatorId(creatorId)
                .assigneeId(autoAssigneeId != null ? autoAssigneeId : dto.getAssigneeId())
                .build();

        order = workOrderRepository.save(order);

        // 2. 记录流转历史
        String remark = autoAssigneeId != null
                ? "员工提交工单，系统已自动分配工程师"
                : "员工提交工单，等待分配";
        historyRepository.save(WorkOrderHistory.builder()
                .workOrderId(order.getId())
                .operatorId(creatorId)
                .toStatus(order.getStatus())
                .remark(remark)
                .build());

        // 3. 通知创建人
        String notifyMsg = autoAssigneeId != null
                ? "您的工单【" + order.getOrderNo() + "】已提交并自动分配工程师，请耐心等待处理。"
                : "您的工单【" + order.getOrderNo() + "】已提交成功，等待管理员分配。";
        notifyUser(creatorId, "工单已提交", notifyMsg, "SYSTEM_NOTICE", order.getId());

        // 4. 通知处理人
        if (autoAssigneeId != null) {
            notifyUser(autoAssigneeId, "新工单分配",
                    "您有一个新的工单【" + order.getOrderNo() + "】" + order.getTitle() + "，请及时处理。",
                    "ORDER_ASSIGNED", order.getId());
        } else {
            // 通知管理员分配
            List<User> admins = userRepository.findAll().stream()
                    .filter(u -> "ADMIN".equals(u.getRole()))
                    .toList();
            for (User admin : admins) {
                notifyUser(admin.getId(), "新工单提醒",
                        "有新的工单【" + order.getOrderNo() + "】需要手动分配。",
                        "SYSTEM_NOTICE", order.getId());
            }
        }

        operationLogService.log(creatorId, getUsername(creatorId), "CREATE_ORDER", "ORDER", order.getId(), "创建工单【" + order.getTitle() + "】");
        log.info("工单创建成功: orderNo={}, autoAssigned={}", order.getOrderNo(), autoAssigneeId != null);
        return toVO(order);
    }

    /**
     * 根据工单类型自动分配对应部门工程师
     * @return 工程师ID，找不到则返回 null
     */
    private Long tryAutoAssign(String typeName, Long creatorId) {
        if (typeName == null || typeName.isEmpty()) return null;

        // 查找工单类型配置
        WorkOrderType typeConfig = workOrderTypeRepository.findAll().stream()
                .filter(t -> t.getName().equals(typeName) && "ENABLED".equals(t.getStatus()))
                .findFirst().orElse(null);

        if (typeConfig == null || typeConfig.getEngineerDept() == null || typeConfig.getEngineerDept().isEmpty()) {
            return null;
        }

        // 查找对应部门启用的工程师
        String engineerDept = typeConfig.getEngineerDept();
        List<User> engineers = userRepository.findAll().stream()
                .filter(u -> "ENGINEER".equals(u.getRole())
                        && "ENABLED".equals(u.getAccountStatus())
                        && engineerDept.equals(u.getDepartment()))
                .toList();

        if (engineers.isEmpty()) {
            log.warn("部门 [{}] 没有可用的工程师，工单进入待分配池", engineerDept);
            return null;
        }

        // 简单轮询：选择当前处理中工单最少的工程师
        User selectedEngineer = engineers.stream()
                .min((a, b) -> {
                    long aCount = workOrderRepository.findAll().stream()
                            .filter(o -> "PROCESSING".equals(o.getStatus()) && a.getId().equals(o.getAssigneeId()))
                            .count();
                    long bCount = workOrderRepository.findAll().stream()
                            .filter(o -> "PROCESSING".equals(o.getStatus()) && b.getId().equals(o.getAssigneeId()))
                            .count();
                    return Long.compare(aCount, bCount);
                })
                .orElse(engineers.get(0));

        log.info("自动分配: type={}, dept={}, engineer={}", typeName, engineerDept, selectedEngineer.getUsername());
        return selectedEngineer.getId();
    }

    @Override
    public WorkOrderVO findById(Long orderId, Long currentUserId, String currentRole, String currentDept) {
        WorkOrder order = workOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("工单不存在: id=" + orderId));

        // 权限校验：非 ADMIN 只能看自己范围内的工单
        if (!"ADMIN".equals(currentRole) && !canView(order, currentUserId, currentRole, currentDept)) {
            throw new RuntimeException("无权查看该工单");
        }

        WorkOrderVO vo = toVO(order);

        // 加载留言
        List<Comment> comments = commentRepository.findByWorkOrderIdOrderByCreatedAtAsc(orderId);
        Set<Long> userIds = new HashSet<>();
        comments.forEach(c -> userIds.add(c.getUserId()));
        Map<Long, String> userNames = getUserNames(userIds);
        vo.setComments(comments.stream().map(c -> {
            CommentVO cv = CommentVO.fromEntity(c);
            cv.setUsername(userNames.getOrDefault(c.getUserId(), "未知"));
            return cv;
        }).collect(Collectors.toList()));

        // 加载流转记录
        List<WorkOrderHistory> histories = historyRepository.findByWorkOrderIdOrderByCreatedAtAsc(orderId);
        histories.forEach(h -> userIds.add(h.getOperatorId()));
        Map<Long, String> allUserNames = getUserNames(userIds); // 合并后再查一次
        vo.setHistories(histories.stream().map(h -> {
            WorkOrderHistoryVO hv = WorkOrderHistoryVO.fromEntity(h);
            hv.setOperatorName(allUserNames.getOrDefault(h.getOperatorId(), "未知"));
            return hv;
        }).collect(Collectors.toList()));

        // 加载附件
        vo.setAttachments(attachmentRepository.findByWorkOrderIdOrderByCreatedAtAsc(orderId)
                .stream().map(AttachmentVO::fromWorkOrder).collect(Collectors.toList()));

        return vo;
    }

    /** 判断用户是否有权查看某个工单 */
    private boolean canView(WorkOrder order, Long userId, String role, String dept) {
        // 自己的工单
        if (userId.equals(order.getCreatorId()) || userId.equals(order.getAssigneeId())) {
            return true;
        }
        // 根据工单类型查权限
        Set<String> visibleTypes = getVisibleTypes(role, dept, userId);
        return visibleTypes.contains(order.getType());
    }

    @Override
    public PageResult<WorkOrderVO> findAll(Pageable pageable, String status, String priority,
                                           String type, Long creatorId, Long assigneeId, String keyword,
                                           Long currentUserId, String currentRole, String currentDept) {
        // 1. 计算当前用户可见的工单类型列表
        Set<String> visibleTypes = getVisibleTypes(currentRole, currentDept, currentUserId);

        Specification<WorkOrder> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // === 部门隔离：非 ADMIN 只能看自己范围内的工单 ===
            if (!"ADMIN".equals(currentRole)) {
                if ("USER".equals(currentRole)) {
                    // 员工: 自己创建的 OR 同部门可见类型的工单
                    Predicate selfCreated = cb.equal(root.get("creatorId"), currentUserId);
                    if (!visibleTypes.isEmpty()) {
                        Predicate deptTypes = root.get("type").in(visibleTypes);
                        predicates.add(cb.or(selfCreated, deptTypes));
                    } else {
                        predicates.add(selfCreated);
                    }
                } else if ("ENGINEER".equals(currentRole)) {
                    // 工程师: 分配给我的 OR 我部门负责类型的工单
                    Predicate assignedToMe = cb.equal(root.get("assigneeId"), currentUserId);
                    if (!visibleTypes.isEmpty()) {
                        Predicate deptTypes = root.get("type").in(visibleTypes);
                        predicates.add(cb.or(assignedToMe, deptTypes));
                    } else {
                        predicates.add(assignedToMe);
                    }
                }
            }
            // ADMIN 不加限制，看全部

            // === 前端筛选条件 ===
            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null && !priority.isEmpty()) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (type != null && !type.isEmpty()) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (creatorId != null) {
                predicates.add(cb.equal(root.get("creatorId"), creatorId));
            }
            if (assigneeId != null) {
                predicates.add(cb.equal(root.get("assigneeId"), assigneeId));
            }
            if (keyword != null && !keyword.isEmpty()) {
                Predicate titleLike = cb.like(root.get("title"), "%" + keyword + "%");
                Predicate orderNoLike = cb.like(root.get("orderNo"), "%" + keyword + "%");
                predicates.add(cb.or(titleLike, orderNoLike));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<WorkOrder> page = workOrderRepository.findAll(spec, pageable);
        return PageResult.of(page.map(this::toVO));
    }

    /**
     * 获取当前用户可见/负责的工单类型集合
     */
    private Set<String> getVisibleTypes(String role, String dept, Long userId) {
        if ("ADMIN".equals(role)) return Collections.emptySet(); // ADMIN 不限制

        List<WorkOrderType> allTypes = workOrderTypeRepository.findByStatusOrderBySortOrderAsc("ENABLED");

        if ("USER".equals(role)) {
            // 员工: visibleDept 包含自己部门或为 ALL
            return allTypes.stream()
                    .filter(t -> t.getVisibleDept() == null
                            || t.getVisibleDept().isBlank()
                            || "ALL".equalsIgnoreCase(t.getVisibleDept())
                            || Arrays.stream(t.getVisibleDept().split(","))
                                    .map(String::trim)
                                    .anyMatch(d -> d.equals(dept)))
                    .map(WorkOrderType::getName)
                    .collect(Collectors.toSet());
        }

        if ("ENGINEER".equals(role)) {
            // 工程师: engineerDept 匹配自己部门
            return allTypes.stream()
                    .filter(t -> dept != null && dept.equals(t.getEngineerDept()))
                    .map(WorkOrderType::getName)
                    .collect(Collectors.toSet());
        }

        return Collections.emptySet();
    }

    @Override
    public PageResult<WorkOrderVO> findByCreatorId(Long creatorId, Pageable pageable) {
        Page<WorkOrder> page = workOrderRepository.findByCreatorId(creatorId, pageable);
        return PageResult.of(page.map(this::toVO));
    }

    @Override
    public PageResult<WorkOrderVO> findByAssigneeId(Long assigneeId, Pageable pageable) {
        Page<WorkOrder> page = workOrderRepository.findByAssigneeId(assigneeId, pageable);
        return PageResult.of(page.map(this::toVO));
    }

    @Override
    public PageResult<WorkOrderVO> findByStatus(String status, Pageable pageable) {
        Page<WorkOrder> page = workOrderRepository.findByStatus(status, pageable);
        return PageResult.of(page.map(this::toVO));
    }

    @Override
    @Transactional
    public WorkOrderVO accept(Long orderId, Long engineerId) {
        WorkOrder order = workOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("工单不存在: id=" + orderId));

        String oldStatus = order.getStatus();
        order.setAssigneeId(engineerId);
        order.setStatus("PROCESSING");
        order = workOrderRepository.save(order);

        // 记录流转历史
        historyRepository.save(WorkOrderHistory.builder()
                .workOrderId(order.getId())
                .operatorId(engineerId)
                .fromStatus(oldStatus)
                .toStatus("PROCESSING")
                .remark("工程师接单，开始处理")
                .build());

        // 通知创建人
        notifyUser(order.getCreatorId(), "工单处理中",
                "您的工单【" + order.getOrderNo() + "】已有工程师接单处理中。",
                "SYSTEM_NOTICE", order.getId());

        operationLogService.log(engineerId, getUsername(engineerId), "ACCEPT_ORDER", "ORDER", order.getId(), "工程师接单: " + order.getOrderNo());
        log.info("工单接单: orderNo={}, engineerId={}", order.getOrderNo(), engineerId);
        return toVO(order);
    }

    @Override
    @Transactional
    public WorkOrderVO complete(Long orderId, Long operatorId, CompleteOrderDTO dto) {
        WorkOrder order = workOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("工单不存在: id=" + orderId));

        String oldStatus = order.getStatus();
        order.setStatus("COMPLETED");
        order.setResolution(dto.getResolution());
        order.setCompletedAt(LocalDateTime.now());
        order = workOrderRepository.save(order);

        // 记录流转历史
        historyRepository.save(WorkOrderHistory.builder()
                .workOrderId(order.getId())
                .operatorId(operatorId)
                .fromStatus(oldStatus)
                .toStatus("COMPLETED")
                .remark("工单处理完成: " + (dto.getResolution() != null ? dto.getResolution() : ""))
                .build());

        // 通知创建人
        notifyUser(order.getCreatorId(), "工单已解决",
                "您的工单【" + order.getOrderNo() + "】已处理完成，请验收评价。",
                "ORDER_COMPLETED", order.getId());

        operationLogService.log(operatorId, getUsername(operatorId), "COMPLETE_ORDER", "ORDER", order.getId(), "完成工单: " + order.getOrderNo());
        log.info("工单完成: orderNo={}", order.getOrderNo());
        return toVO(order);
    }

    @Override
    @Transactional
    public WorkOrderVO reject(Long orderId, Long operatorId, CompleteOrderDTO dto) {
        WorkOrder order = workOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("工单不存在: id=" + orderId));

        String oldStatus = order.getStatus();
        order.setStatus("PENDING");
        order.setAssigneeId(null);
        order = workOrderRepository.save(order);

        // 记录流转历史
        historyRepository.save(WorkOrderHistory.builder()
                .workOrderId(order.getId())
                .operatorId(operatorId)
                .fromStatus(oldStatus)
                .toStatus("PENDING")
                .remark("工单被驳回: " + (dto.getRemark() != null ? dto.getRemark() : ""))
                .build());

        // 通知创建人
        notifyUser(order.getCreatorId(), "工单被退回",
                "您的工单【" + order.getOrderNo() + "】已被退回: " +
                (dto.getRemark() != null ? dto.getRemark() : "请补充信息后重新提交"),
                "SYSTEM_NOTICE", order.getId());

        operationLogService.log(operatorId, getUsername(operatorId), "REJECT_ORDER", "ORDER", order.getId(), "驳回工单: " + order.getOrderNo());
        log.info("工单驳回: orderNo={}", order.getOrderNo());
        return toVO(order);
    }

    @Override
    @Transactional
    public WorkOrderVO rate(Long orderId, Long userId, RatingDTO dto) {
        WorkOrder order = workOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("工单不存在: id=" + orderId));

        if (!order.getCreatorId().equals(userId)) {
            throw new RuntimeException("只有工单创建人才能评价");
        }
        if (!"COMPLETED".equals(order.getStatus())) {
            throw new RuntimeException("只能评价已完成的工单");
        }

        order.setRating(dto.getRating());
        order.setRatingComment(dto.getRatingComment());
        order.setRatedAt(LocalDateTime.now());
        order = workOrderRepository.save(order);

        // 通知处理人
        if (order.getAssigneeId() != null) {
            notifyUser(order.getAssigneeId(), "工单获得评价",
                    "工单【" + order.getOrderNo() + "】获得 " + dto.getRating() + " 星评价。",
                    "SYSTEM_NOTICE", order.getId());
        }

        log.info("工单评价: orderNo={}, rating={}", order.getOrderNo(), dto.getRating());
        return toVO(order);
    }

    @Override
    @Transactional
    public WorkOrderVO assign(Long orderId, Long assigneeId, Long operatorId) {
        WorkOrder order = workOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("工单不存在: id=" + orderId));

        String oldStatus = order.getStatus();
        order.setAssigneeId(assigneeId);
        if ("PENDING".equals(order.getStatus())) {
            order.setStatus("PROCESSING");
        }
        order = workOrderRepository.save(order);

        historyRepository.save(WorkOrderHistory.builder()
                .workOrderId(order.getId())
                .operatorId(operatorId)
                .fromStatus(oldStatus)
                .toStatus(order.getStatus())
                .remark("管理员分配工单给工程师")
                .build());

        // 通知处理人
        notifyUser(assigneeId, "新工单分配",
                "您有一个新的工单【" + order.getOrderNo() + "】" + order.getTitle() + "，请及时处理。",
                "ORDER_ASSIGNED", order.getId());

        operationLogService.log(operatorId, getUsername(operatorId), "ASSIGN_ORDER", "ORDER", order.getId(), "分配工单给工程师: " + order.getOrderNo());
        log.info("工单分配: orderNo={}, assigneeId={}, operatorId={}", order.getOrderNo(), assigneeId, operatorId);
        return toVO(order);
    }

    @Override
    @Transactional
    public WorkOrderVO updateStatus(Long orderId, String status) {
        WorkOrder order = workOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("工单不存在: id=" + orderId));

        String oldStatus = order.getStatus();
        order.setStatus(status);
        if ("COMPLETED".equals(status) || "CLOSED".equals(status)) {
            order.setCompletedAt(LocalDateTime.now());
        }
        order = workOrderRepository.save(order);

        historyRepository.save(WorkOrderHistory.builder()
                .workOrderId(order.getId())
                .operatorId(order.getCreatorId())
                .fromStatus(oldStatus)
                .toStatus(status)
                .remark("状态变更: " + oldStatus + " → " + status)
                .build());

        log.info("工单状态更新: orderNo={}, status={}", order.getOrderNo(), status);
        return toVO(order);
    }

    @Override
    @Transactional
    public WorkOrderVO update(Long orderId, WorkOrderDTO dto) {
        WorkOrder order = workOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("工单不存在: id=" + orderId));

        if (dto.getTitle() != null) order.setTitle(dto.getTitle());
        if (dto.getContent() != null) order.setContent(dto.getContent());
        if (dto.getPriority() != null) order.setPriority(dto.getPriority());
        if (dto.getType() != null) order.setType(dto.getType());
        if (dto.getAssigneeId() != null) order.setAssigneeId(dto.getAssigneeId());

        order = workOrderRepository.save(order);
        return toVO(order);
    }

    @Override
    @Transactional
    public CommentVO addComment(Long orderId, Long userId, AddCommentDTO dto) {
        WorkOrder order = workOrderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("工单不存在: id=" + orderId));

        Comment comment = Comment.builder()
                .workOrderId(orderId)
                .userId(userId)
                .content(dto.getContent())
                .build();
        comment = commentRepository.save(comment);

        // 通知工单相关人员
        if (!userId.equals(order.getCreatorId())) {
            notifyUser(order.getCreatorId(), "新留言提醒",
                    "您的工单【" + order.getOrderNo() + "】有新留言。",
                    "COMMENT_ADDED", order.getId());
        }
        if (order.getAssigneeId() != null && !userId.equals(order.getAssigneeId())) {
            notifyUser(order.getAssigneeId(), "新留言提醒",
                    "您处理的工单【" + order.getOrderNo() + "】有新留言。",
                    "COMMENT_ADDED", order.getId());
        }

        operationLogService.log(userId, getUsername(userId), "ADD_COMMENT", "ORDER", order.getId(), "在工单中添加留言");
        CommentVO vo = CommentVO.fromEntity(comment);
        userRepository.findById(userId)
                .ifPresent(u -> vo.setUsername(u.getUsername()));
        return vo;
    }

    @Override
    @Transactional
    public void delete(Long orderId) {
        if (!workOrderRepository.existsById(orderId)) {
            throw new RuntimeException("工单不存在: id=" + orderId);
        }
        workOrderRepository.deleteById(orderId);
        log.info("工单删除成功: id={}", orderId);
    }

    @Override
    public UserVO getUserInfo(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在: id=" + userId));
        return UserVO.fromEntity(user);
    }

    // ==================== 内部方法 ====================

    private WorkOrderVO toVO(WorkOrder order) {
        WorkOrderVO vo = WorkOrderVO.fromEntity(order);
        Set<Long> ids = new HashSet<>();
        ids.add(order.getCreatorId());
        if (order.getAssigneeId() != null) ids.add(order.getAssigneeId());
        Map<Long, String> userNames = getUserNames(ids);
        vo.setCreatorName(userNames.getOrDefault(order.getCreatorId(), "未知"));
        if (order.getAssigneeId() != null) {
            vo.setAssigneeName(userNames.getOrDefault(order.getAssigneeId(), "未知"));
        }
        return vo;
    }

    /** 批量查用户名（只查需要的ID，不再全量扫表） */
    private Map<Long, String> getUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) return Collections.emptyMap();
        return userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
    }

    private void notifyUser(Long userId, String title, String content, String type, Long relatedId) {
        try {
            notificationRepository.save(Notification.builder()
                    .userId(userId)
                    .title(title)
                    .content(content)
                    .type(type)
                    .isRead(false)
                    .relatedId(relatedId)
                    .build());
        } catch (Exception e) {
            log.warn("通知创建失败: userId={}, title={}", userId, title, e);
        }
    }

    private String generateOrderNo() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String uuid = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        return "WO" + date + uuid;
    }

    private String getUsername(Long userId) {
        if (userId == null) return null;
        return userRepository.findById(userId).map(User::getUsername).orElse(null);
    }
}
