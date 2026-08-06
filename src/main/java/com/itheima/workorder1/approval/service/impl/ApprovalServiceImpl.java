package com.itheima.workorder1.approval.service.impl;

import com.itheima.workorder1.approval.dto.*;
import com.itheima.workorder1.approval.entity.*;
import com.itheima.workorder1.approval.repository.*;
import com.itheima.workorder1.approval.service.ApprovalService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.entity.Notification;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.NotificationRepository;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.service.OperationLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 审批服务实现（用户端）
 * 核心业务逻辑：提交、审批、驳回、撤回、待办/已办查询
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

    private final ApprovalTemplateRepository templateRepository;
    private final ApprovalNodeRepository nodeRepository;
    private final ApprovalInstanceRepository instanceRepository;
    private final ApprovalRecordRepository recordRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final OperationLogService operationLogService;

    // ==================== 提交审批 ====================

    @Override
    @Transactional
    public ApprovalInstanceVO submit(SubmitApprovalDTO dto, Long applicantId) {
        // 1. 校验模板
        ApprovalTemplate template = templateRepository.findById(dto.getTemplateId())
                .orElseThrow(() -> new RuntimeException("审批模板不存在"));
        if (!"ENABLED".equals(template.getStatus())) {
            throw new RuntimeException("该审批模板已禁用");
        }

        // 2. 加载模板节点链
        List<ApprovalNode> nodes = nodeRepository
                .findByTemplateIdAndIsDeletedFalseOrderBySequenceOrderAsc(template.getId());
        if (nodes.isEmpty()) {
            throw new RuntimeException("审批模板尚未配置审批节点");
        }

        // 3. 创建审批实例
        ApprovalNode firstNode = nodes.get(0);
        ApprovalInstance instance = ApprovalInstance.builder()
                .templateId(template.getId())
                .applicantId(applicantId)
                .title(dto.getTitle())
                .formData(dto.getFormData())
                .status("APPROVING")
                .currentNodeOrder(firstNode.getSequenceOrder())
                .submittedAt(LocalDateTime.now())
                .build();
        instance = instanceRepository.save(instance);

        // 4. 解析第一个节点的审批人并创建审批记录
        List<Long> approverIds = resolveApprovers(firstNode, applicantId);
        List<ApprovalRecord> records = new ArrayList<>();
        for (Long approverId : approverIds) {
            records.add(ApprovalRecord.builder()
                    .instanceId(instance.getId())
                    .nodeOrder(firstNode.getSequenceOrder())
                    .approverId(approverId)
                    .build());
        }
        recordRepository.saveAll(records);

        // 5. 通知第一节点审批人
        String applicantName = getUserName(applicantId);
        for (Long approverId : approverIds) {
            notifyUser(approverId, "新的审批待办",
                    applicantName + "提交了审批【" + dto.getTitle() + "】，请及时审批。",
                    "SYSTEM_NOTICE", instance.getId());
        }

        // 6. 记操作日志
        operationLogService.log(applicantId, applicantName, "SUBMIT_APPROVAL",
                "APPROVAL", instance.getId(), "提交审批: " + dto.getTitle());

        return toVO(instance);
    }

    // ==================== 审批通过 ====================

    @Override
    @Transactional
    public ApprovalRecordVO approve(Long recordId, ApprovalActionDTO dto, Long approverId) {
        // 1. 校验审批记录
        ApprovalRecord record = recordRepository.findById(recordId)
                .orElseThrow(() -> new RuntimeException("审批记录不存在"));
        if (!record.getApproverId().equals(approverId)) {
            throw new RuntimeException("无权操作他人的审批记录");
        }
        if (record.getAction() != null) {
            throw new RuntimeException("该审批记录已操作过，不能重复操作");
        }

        // 2. 校验实例状态
        ApprovalInstance instance = instanceRepository.findById(record.getInstanceId())
                .orElseThrow(() -> new RuntimeException("审批实例不存在"));
        if (!"APPROVING".equals(instance.getStatus())) {
            throw new RuntimeException("该审批已结束，不能继续审批");
        }

        // 3. 设置审批结果
        record.setAction("APPROVE");
        record.setComment(dto.getComment());
        recordRepository.save(record);

        String approverName = getUserName(approverId);

        // 4. 判断当前节点是否完成
        if (checkNodeComplete(instance, record.getNodeOrder())) {
            // 节点完成 → 查找下一个节点
            ApprovalNode nextNode = findNextNode(instance);
            if (nextNode != null) {
                // 推进到下一节点
                advanceToNextNode(instance, nextNode);
            } else {
                // 全部通过
                completeInstance(instance, "APPROVED");
                notifyUser(instance.getApplicantId(), "审批已通过",
                        "您的审批【" + instance.getTitle() + "】已全部通过。",
                        "SYSTEM_NOTICE", instance.getId());
            }
        } else {
            // 节点未完成 → 通知申请人进度
            notifyUser(instance.getApplicantId(), "审批进度更新",
                    "您的审批【" + instance.getTitle() + "】已有 " + approverName + " 同意，等待该节点其他审批人操作。",
                    "SYSTEM_NOTICE", instance.getId());
        }

        // 5. 记操作日志
        operationLogService.log(approverId, approverName, "APPROVE",
                "APPROVAL", instance.getId(), "审批通过: " + instance.getTitle());

        return ApprovalRecordVO.fromEntity(record);
    }

    // ==================== 审批驳回 ====================

    @Override
    @Transactional
    public ApprovalRecordVO reject(Long recordId, ApprovalActionDTO dto, Long approverId) {
        // 1. 校验审批记录
        ApprovalRecord record = recordRepository.findById(recordId)
                .orElseThrow(() -> new RuntimeException("审批记录不存在"));
        if (!record.getApproverId().equals(approverId)) {
            throw new RuntimeException("无权操作他人的审批记录");
        }
        if (record.getAction() != null) {
            throw new RuntimeException("该审批记录已操作过，不能重复操作");
        }

        // 2. 校验实例状态
        ApprovalInstance instance = instanceRepository.findById(record.getInstanceId())
                .orElseThrow(() -> new RuntimeException("审批实例不存在"));
        if (!"APPROVING".equals(instance.getStatus())) {
            throw new RuntimeException("该审批已结束，不能继续审批");
        }

        // 3. 设置审批结果
        record.setAction("REJECT");
        record.setComment(dto.getComment());
        recordRepository.save(record);

        // 4. 驳回 → 整个实例直接结束
        completeInstance(instance, "REJECTED");

        // 5. 通知申请人
        String approverName = getUserName(approverId);
        String rejectMsg = dto.getComment() != null && !dto.getComment().isEmpty()
                ? approverName + "驳回了您的审批【" + instance.getTitle() + "】，理由: " + dto.getComment()
                : approverName + "驳回了您的审批【" + instance.getTitle() + "】";
        notifyUser(instance.getApplicantId(), "审批被驳回", rejectMsg, "SYSTEM_NOTICE", instance.getId());

        // 6. 通知其他未操作的审批人
        List<ApprovalRecord> pendingRecords = recordRepository
                .findByInstanceIdAndNodeOrderOrderByCreatedAtAsc(instance.getId(), record.getNodeOrder());
        for (ApprovalRecord pr : pendingRecords) {
            if (pr.getAction() == null && !pr.getApproverId().equals(approverId)) {
                notifyUser(pr.getApproverId(), "审批已终止",
                        "审批【" + instance.getTitle() + "】已被 " + approverName + " 驳回，无需继续审批。",
                        "SYSTEM_NOTICE", instance.getId());
            }
        }

        // 7. 记操作日志
        operationLogService.log(approverId, approverName, "REJECT_APPROVAL",
                "APPROVAL", instance.getId(), "审批驳回: " + instance.getTitle());

        return ApprovalRecordVO.fromEntity(record);
    }

    // ==================== 撤回审批 ====================

    @Override
    @Transactional
    public ApprovalInstanceVO withdraw(Long instanceId, Long applicantId) {
        ApprovalInstance instance = instanceRepository.findById(instanceId)
                .orElseThrow(() -> new RuntimeException("审批实例不存在"));

        if (!instance.getApplicantId().equals(applicantId)) {
            throw new RuntimeException("只有申请人可以撤回审批");
        }
        if (!"DRAFT".equals(instance.getStatus()) && !"APPROVING".equals(instance.getStatus())) {
            throw new RuntimeException("只有草稿或审批中的申请可以撤回");
        }

        instance.setStatus("WITHDRAWN");
        instance.setCompletedAt(LocalDateTime.now());
        instanceRepository.save(instance);

        // 通知所有未操作的审批人
        List<ApprovalRecord> allRecords = recordRepository.findByInstanceIdOrderByCreatedAtAsc(instanceId);
        String applicantName = getUserName(applicantId);
        for (ApprovalRecord r : allRecords) {
            if (r.getAction() == null) {
                notifyUser(r.getApproverId(), "审批已撤回",
                        applicantName + "撤回了审批【" + instance.getTitle() + "】，无需继续审批。",
                        "SYSTEM_NOTICE", instance.getId());
            }
        }

        operationLogService.log(applicantId, applicantName, "WITHDRAW_APPROVAL",
                "APPROVAL", instance.getId(), "撤回审批: " + instance.getTitle());

        return toVO(instance);
    }

    // ==================== 查询方法 ====================

    @Override
    public PageResult<ApprovalInstanceVO> findMyInstances(Long applicantId, Pageable pageable, String status) {
        Page<ApprovalInstance> page;
        if (status != null && !status.isEmpty()) {
            page = instanceRepository.findByApplicantIdAndStatusOrderByCreatedAtDesc(applicantId, status, pageable);
        } else {
            page = instanceRepository.findByApplicantIdOrderByCreatedAtDesc(applicantId, pageable);
        }

        // 批量查用户名和模板名
        Map<Long, String> userNames = getUserNames(page.getContent().stream()
                .map(ApprovalInstance::getApplicantId).collect(Collectors.toSet()));
        Map<Long, String> templateNames = getTemplateNames(page.getContent().stream()
                .map(ApprovalInstance::getTemplateId).collect(Collectors.toSet()));

        List<ApprovalInstanceVO> vos = page.getContent().stream().map(i -> {
            ApprovalInstanceVO vo = ApprovalInstanceVO.fromEntity(i);
            vo.setApplicantName(userNames.getOrDefault(i.getApplicantId(), "未知"));
            vo.setTemplateName(templateNames.getOrDefault(i.getTemplateId(), "(模板已删除)"));
            // 获取申请人部门
            userRepository.findById(i.getApplicantId())
                    .ifPresent(u -> vo.setApplicantDepartment(u.getDepartment()));
            return vo;
        }).collect(Collectors.toList());

        return new PageResult<>(page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), vos);
    }

    @Override
    public ApprovalInstanceVO findById(Long instanceId, Long currentUserId) {
        ApprovalInstance instance = instanceRepository.findById(instanceId)
                .orElseThrow(() -> new RuntimeException("审批实例不存在"));

        ApprovalInstanceVO vo = toVO(instance);

        // 加载审批记录
        List<ApprovalRecord> records = recordRepository.findByInstanceIdOrderByCreatedAtAsc(instanceId);
        Set<Long> approverIds = records.stream()
                .map(ApprovalRecord::getApproverId).collect(Collectors.toSet());
        Map<Long, String> userNames = getUserNames(approverIds);

        vo.setRecords(records.stream().map(r -> {
            ApprovalRecordVO rv = ApprovalRecordVO.fromEntity(r);
            rv.setApproverName(userNames.getOrDefault(r.getApproverId(), "未知"));
            return rv;
        }).collect(Collectors.toList()));

        return vo;
    }

    @Override
    public PageResult<ApprovalPendingVO> findPending(Long approverId, Pageable pageable) {
        // 查出所有待处理的记录
        List<ApprovalRecord> pendingRecords = recordRepository.findByApproverIdAndActionIsNull(approverId);

        // 关联实例，过滤掉已结束的实例
        List<ApprovalPendingVO> allVos = new ArrayList<>();
        Set<Long> applicantIds = new HashSet<>();
        Set<Long> templateIds = new HashSet<>();

        for (ApprovalRecord record : pendingRecords) {
            ApprovalInstance instance = instanceRepository.findById(record.getInstanceId()).orElse(null);
            if (instance == null || !"APPROVING".equals(instance.getStatus())) {
                continue; // 实例已结束（被其他人驳回或撤回），跳过
            }
            ApprovalPendingVO vo = buildPendingVO(instance, record, null, null);
            allVos.add(vo);
            applicantIds.add(instance.getApplicantId());
            templateIds.add(instance.getTemplateId());
        }

        // 批量查用户名和模板名
        Map<Long, String> userNames = getUserNames(applicantIds);
        Map<Long, String> templateNames = getTemplateNames(templateIds);
        // 批量查部门
        Map<Long, String> departments = getDepartments(applicantIds);

        // 填充名称，按创建时间排序
        allVos.forEach(vo -> {
            vo.setApplicantName(userNames.getOrDefault(vo.getApplicantId(), "未知"));
            vo.setApplicantDepartment(departments.get(vo.getApplicantId()));
            vo.setTemplateName(templateNames.getOrDefault(vo.getTemplateId(), "(模板已删除)"));
        });
        allVos.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));

        // 手动分页
        return manualPage(allVos, pageable);
    }

    @Override
    public PageResult<ApprovalPendingVO> findProcessed(Long approverId, Pageable pageable) {
        // 查出所有已处理的记录
        List<ApprovalRecord> processedRecords = recordRepository
                .findByApproverIdAndActionIsNotNullOrderByCreatedAtDesc(approverId);

        // 按实例去重（保留每个实例最新的记录）
        Map<Long, ApprovalRecord> latestPerInstance = new LinkedHashMap<>();
        for (ApprovalRecord r : processedRecords) {
            latestPerInstance.putIfAbsent(r.getInstanceId(), r);
        }

        List<ApprovalPendingVO> allVos = new ArrayList<>();
        Set<Long> applicantIds = new HashSet<>();
        Set<Long> templateIds = new HashSet<>();

        for (ApprovalRecord record : latestPerInstance.values()) {
            ApprovalInstance instance = instanceRepository.findById(record.getInstanceId()).orElse(null);
            if (instance == null) continue;
            ApprovalPendingVO vo = buildPendingVO(instance, null, record.getAction(), record.getComment());
            allVos.add(vo);
            applicantIds.add(instance.getApplicantId());
            templateIds.add(instance.getTemplateId());
        }

        // 批量查用户名和模板名
        Map<Long, String> userNames = getUserNames(applicantIds);
        Map<Long, String> templateNames = getTemplateNames(templateIds);
        Map<Long, String> departments = getDepartments(applicantIds);

        allVos.forEach(vo -> {
            vo.setApplicantName(userNames.getOrDefault(vo.getApplicantId(), "未知"));
            vo.setApplicantDepartment(departments.get(vo.getApplicantId()));
            vo.setTemplateName(templateNames.getOrDefault(vo.getTemplateId(), "(模板已删除)"));
        });

        return manualPage(allVos, pageable);
    }

    // ==================== 审批人解析 ====================

    /**
     * 根据节点配置解析实际审批人列表
     */
    private List<Long> resolveApprovers(ApprovalNode node, Long applicantId) {
        switch (node.getApproverType()) {
            case "SPECIFIC_USER":
                Long userId = Long.parseLong(node.getApproverValue());
                if (!userRepository.existsById(userId)) {
                    throw new RuntimeException("指定审批人不存在: " + userId);
                }
                return Collections.singletonList(userId);

            case "ROLE_LEADER":
            case "DEPARTMENT_HEAD":
                // 查找申请人同部门中角色为 ADMIN 的启用用户
                User applicant = userRepository.findById(applicantId)
                        .orElseThrow(() -> new RuntimeException("申请人不存在"));
                List<User> deptAdmins = userRepository.findAll().stream()
                        .filter(u -> "ADMIN".equals(u.getRole())
                                && "ENABLED".equals(u.getAccountStatus())
                                && applicant.getDepartment() != null
                                && applicant.getDepartment().equals(u.getDepartment()))
                        .collect(Collectors.toList());
                if (deptAdmins.isEmpty()) {
                    throw new RuntimeException("未找到" + (applicant.getDepartment() != null
                            ? "【" + applicant.getDepartment() + "】部门" : "") + "的负责人，请联系管理员配置");
                }
                return deptAdmins.stream().map(User::getId).collect(Collectors.toList());

            case "ROLE_MANAGER":
                // 查找所有角色为 ADMIN 的启用用户
                List<User> allAdmins = userRepository.findAll().stream()
                        .filter(u -> "ADMIN".equals(u.getRole())
                                && "ENABLED".equals(u.getAccountStatus()))
                        .collect(Collectors.toList());
                if (allAdmins.isEmpty()) {
                    throw new RuntimeException("未找到全局管理员");
                }
                return allAdmins.stream().map(User::getId).collect(Collectors.toList());

            default:
                throw new RuntimeException("不支持的审批人类型: " + node.getApproverType());
        }
    }

    // ==================== 节点逻辑 ====================

    /**
     * 判断当前节点是否已完成（所有审批人都操作过了，且根据签署类型判断）
     */
    private boolean checkNodeComplete(ApprovalInstance instance, Integer nodeOrder) {
        List<ApprovalRecord> records = recordRepository
                .findByInstanceIdAndNodeOrderOrderByCreatedAtAsc(instance.getId(), nodeOrder);

        List<ApprovalNode> nodes = nodeRepository
                .findByTemplateIdAndSequenceOrderAndIsDeletedFalse(instance.getTemplateId(), nodeOrder);

        if (nodes.isEmpty()) return true; // 节点已被删除，视为完成

        ApprovalNode node = nodes.get(0);

        if ("OR_SIGN".equals(node.getSignType())) {
            // 或签：任一审批人同意即通过
            return records.stream().anyMatch(r -> "APPROVE".equals(r.getAction()));
        } else {
            // 会签：所有审批人都同意才通过
            return records.stream().allMatch(r -> "APPROVE".equals(r.getAction()));
        }
    }

    /**
     * 查找下一个需要审批的节点（跳过条件不满足的节点）
     */
    private ApprovalNode findNextNode(ApprovalInstance instance) {
        List<ApprovalNode> allNodes = nodeRepository
                .findByTemplateIdAndIsDeletedFalseOrderBySequenceOrderAsc(instance.getTemplateId());

        int currentOrder = instance.getCurrentNodeOrder();

        for (ApprovalNode node : allNodes) {
            if (node.getSequenceOrder() > currentOrder) {
                // 评估条件表达式
                if (node.getConditionExpression() != null
                        && !node.getConditionExpression().trim().isEmpty()) {
                    if (!evaluateCondition(node.getConditionExpression(), instance.getFormData())) {
                        continue; // 条件不满足，跳过此节点
                    }
                }
                return node;
            }
        }

        return null; // 没有更多节点，全部完成
    }

    /**
     * 推进到下一节点
     */
    private void advanceToNextNode(ApprovalInstance instance, ApprovalNode nextNode) {
        instance.setCurrentNodeOrder(nextNode.getSequenceOrder());
        instanceRepository.save(instance);

        // 为下一节点创建审批记录
        List<Long> approverIds = resolveApprovers(nextNode, instance.getApplicantId());
        List<ApprovalRecord> records = new ArrayList<>();
        for (Long approverId : approverIds) {
            records.add(ApprovalRecord.builder()
                    .instanceId(instance.getId())
                    .nodeOrder(nextNode.getSequenceOrder())
                    .approverId(approverId)
                    .build());
        }
        recordRepository.saveAll(records);

        // 通知下一节点审批人
        String applicantName = getUserName(instance.getApplicantId());
        for (Long approverId : approverIds) {
            notifyUser(approverId, "新的审批待办",
                    applicantName + "提交的审批【" + instance.getTitle() + "】流转到您审批（"
                            + nextNode.getNodeName() + "），请及时处理。",
                    "SYSTEM_NOTICE", instance.getId());
        }
    }

    /**
     * 完成实例（通过或驳回）
     */
    private void completeInstance(ApprovalInstance instance, String status) {
        instance.setStatus(status);
        instance.setCompletedAt(LocalDateTime.now());
        instanceRepository.save(instance);
    }

    // ==================== 条件表达式评估 ====================

    /**
     * 评估条件表达式（简单实现，支持 key > value / key >= value / key < value / key <= value / key == value）
     */
    private boolean evaluateCondition(String expression, String formData) {
        if (formData == null || formData.isEmpty()) return false;
        try {
            // 解析表达式: "amount > 5000"
            String[] parts = expression.trim().split("\\s+");
            if (parts.length != 3) {
                log.warn("条件表达式格式不正确: {}", expression);
                return true; // 格式错误时默认通过
            }

            String key = parts[0];
            String operator = parts[1];
            String rawValue = parts[2];

            // 从 formData JSON 中提取值
            String formValueStr = extractJsonValue(formData, key);
            if (formValueStr == null) return false;

            double formValue = Double.parseDouble(formValueStr);
            double threshold = Double.parseDouble(rawValue);

            switch (operator) {
                case ">":  return formValue > threshold;
                case ">=": return formValue >= threshold;
                case "<":  return formValue < threshold;
                case "<=": return formValue <= threshold;
                case "==": return formValue == threshold;
                case "!=": return formValue != threshold;
                default:
                    log.warn("不支持的条件运算符: {}", operator);
                    return true;
            }
        } catch (Exception e) {
            log.warn("条件表达式评估失败: expression={}, error={}", expression, e.getMessage());
            return true; // 评估失败时默认通过，避免阻塞审批
        }
    }

    /**
     * 从 JSON 字符串中提取字段值（简单实现，不用 Jackson 避免依赖）
     */
    private String extractJsonValue(String json, String key) {
        // 简单解析: 查找 "key": value 模式
        String searchKey = "\"" + key + "\"";
        int keyIndex = json.indexOf(searchKey);
        if (keyIndex < 0) return null;

        int colonIndex = json.indexOf(":", keyIndex + searchKey.length());
        if (colonIndex < 0) return null;

        // 跳过冒号后的空白
        int valueStart = colonIndex + 1;
        while (valueStart < json.length() && (json.charAt(valueStart) == ' ' || json.charAt(valueStart) == '\t')) {
            valueStart++;
        }

        // 提取值（到逗号、} 或空白结束）
        StringBuilder value = new StringBuilder();
        boolean inString = false;
        for (int i = valueStart; i < json.length(); i++) {
            char c = json.charAt(i);
            if (inString) {
                if (c == '"') break;
                value.append(c);
            } else {
                if (c == ',') break;
                if (c == '}') break;
                if (c == '"') { inString = true; continue; }
                if (!Character.isWhitespace(c)) value.append(c);
            }
        }
        return value.toString();
    }

    // ==================== 辅助方法 ====================

    private ApprovalInstanceVO toVO(ApprovalInstance instance) {
        ApprovalInstanceVO vo = ApprovalInstanceVO.fromEntity(instance);

        // 填充申请人信息
        userRepository.findById(instance.getApplicantId()).ifPresent(user -> {
            vo.setApplicantName(user.getUsername());
            vo.setApplicantDepartment(user.getDepartment());
        });

        // 填充模板名称
        templateRepository.findById(instance.getTemplateId()).ifPresent(t ->
                vo.setTemplateName(t.getName()));

        return vo;
    }

    private ApprovalPendingVO buildPendingVO(ApprovalInstance instance, ApprovalRecord pendingRecord,
                                              String myAction, String myComment) {
        ApprovalPendingVO vo = new ApprovalPendingVO();
        vo.setInstanceId(instance.getId());
        vo.setTemplateId(instance.getTemplateId());
        vo.setApplicantId(instance.getApplicantId());
        vo.setTitle(instance.getTitle());
        vo.setFormData(instance.getFormData());
        vo.setInstanceStatus(instance.getStatus());
        vo.setPendingRecordId(pendingRecord != null ? pendingRecord.getId() : null);
        vo.setMyAction(myAction);
        vo.setMyComment(myComment);
        vo.setSubmittedAt(instance.getSubmittedAt());
        vo.setCreatedAt(instance.getCreatedAt());
        return vo;
    }

    private String getUserName(Long userId) {
        return userRepository.findById(userId)
                .map(User::getUsername)
                .orElse("未知");
    }

    private Map<Long, String> getUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) return Collections.emptyMap();
        return userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
    }

    private Map<Long, String> getTemplateNames(Set<Long> templateIds) {
        if (templateIds.isEmpty()) return Collections.emptyMap();
        return templateRepository.findAllById(templateIds).stream()
                .collect(Collectors.toMap(ApprovalTemplate::getId, ApprovalTemplate::getName, (a, b) -> a));
    }

    private Map<Long, String> getDepartments(Set<Long> userIds) {
        if (userIds.isEmpty()) return Collections.emptyMap();
        return userRepository.findAllById(userIds).stream()
                .filter(u -> u.getDepartment() != null)
                .collect(Collectors.toMap(User::getId, User::getDepartment, (a, b) -> a));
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

    /**
     * 手动分页
     */
    private <T> PageResult<T> manualPage(List<T> list, Pageable pageable) {
        int totalSize = list.size();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), totalSize);
        int totalPages = (int) Math.ceil((double) totalSize / pageable.getPageSize());

        if (start >= totalSize) {
            List<T> emptyList = Collections.emptyList();
            return new PageResult<>(pageable.getPageNumber(), pageable.getPageSize(),
                    (long) totalSize, totalPages, emptyList);
        }

        List<T> pageContent = list.subList(start, end);
        return new PageResult<>(pageable.getPageNumber(), pageable.getPageSize(),
                (long) totalSize, totalPages, pageContent);
    }

    @Override
    public Map<Long, String> findStatusByInstanceIds(Set<Long> instanceIds) {
        if (instanceIds == null || instanceIds.isEmpty()) return Collections.emptyMap();
        return instanceRepository.findAllById(instanceIds).stream()
                .collect(Collectors.toMap(ApprovalInstance::getId, ApprovalInstance::getStatus, (a, b) -> a));
    }
}
