package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.*;
import com.itheima.workorder1.entity.WorkOrderAttachment;
import com.itheima.workorder1.repository.WorkOrderAttachmentRepository;
import com.itheima.workorder1.service.FileStorageService;
import com.itheima.workorder1.service.WorkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 工单 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;
    private final WorkOrderAttachmentRepository attachmentRepository;
    private final FileStorageService fileStorageService;

    /** 获取当前用户 ID */
    private Long currentUserId(Authentication auth) {
        return (Long) auth.getPrincipal();
    }

    // ==================== 查询 ====================

    /** 分页查询工单列表（支持多条件筛选 + 部门隔离） */
    @GetMapping
    public Result<PageResult<WorkOrderVO>> list(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long creatorId,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) String keyword,
            Authentication authentication) {
        Long userId = currentUserId(authentication);
        UserVO currentUser = workOrderService.getUserInfo(userId);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(workOrderService.findAll(pageable, status, priority, type,
                creatorId, assigneeId, keyword,
                userId, currentUser.getRole(), currentUser.getDepartment()));
    }

    /** 根据 ID 查询工单详情（含留言和流转记录） */
    @GetMapping("/{id}")
    public Result<WorkOrderVO> getById(@PathVariable Long id,
                                       Authentication authentication) {
        Long userId = currentUserId(authentication);
        UserVO currentUser = workOrderService.getUserInfo(userId);
        return Result.ok(workOrderService.findById(id, userId, currentUser.getRole(), currentUser.getDepartment()));
    }

    /** 查询我的工单（ADMIN=全部, ENGINEER=分配给我, USER=我创建的），支持筛选 */
    @GetMapping("/my")
    public Result<PageResult<WorkOrderVO>> myOrders(
            Authentication authentication,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword) {
        Long userId = currentUserId(authentication);
        UserVO currentUser = workOrderService.getUserInfo(userId);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Long filterCreator = null;
        Long filterAssignee = null;
        if ("USER".equals(currentUser.getRole())) {
            filterCreator = userId;
        } else if ("ENGINEER".equals(currentUser.getRole())) {
            filterAssignee = userId;
        }
        // ADMIN 不过滤，看全部

        return Result.ok(workOrderService.findAll(pageable,
                status, priority, type, filterCreator, filterAssignee, keyword,
                userId, currentUser.getRole(), currentUser.getDepartment()));
    }

    /** 查询待处理工单（处理人维度） */
    @GetMapping("/assigned")
    public Result<PageResult<WorkOrderVO>> assignedOrders(
            Authentication authentication,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(workOrderService.findByAssigneeId(currentUserId(authentication), pageable));
    }

    /** 根据状态筛选工单 */
    @GetMapping("/status/{status}")
    public Result<PageResult<WorkOrderVO>> byStatus(
            @PathVariable String status,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(workOrderService.findByStatus(status, pageable));
    }

    // ==================== 创建/更新/删除 ====================

    /** 创建工单 */
    @PostMapping
    public Result<WorkOrderVO> create(@Valid @RequestBody WorkOrderDTO dto,
                                      Authentication authentication) {
        return Result.ok(workOrderService.create(dto, currentUserId(authentication)));
    }

    /** 更新工单内容 */
    @PutMapping("/{id}")
    public Result<WorkOrderVO> update(@PathVariable Long id,
                                      @Valid @RequestBody WorkOrderDTO dto) {
        return Result.ok(workOrderService.update(id, dto));
    }

    /** 删除工单 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        workOrderService.delete(id);
        return Result.ok();
    }

    // ==================== 工单流转操作 ====================

    /** 接单（工程师） */
    @PutMapping("/{id}/accept")
    public Result<WorkOrderVO> accept(@PathVariable Long id,
                                      Authentication authentication) {
        return Result.ok(workOrderService.accept(id, currentUserId(authentication)));
    }

    /** 完成工单（填写处理方案） */
    @PutMapping("/{id}/complete")
    public Result<WorkOrderVO> complete(@PathVariable Long id,
                                        @RequestBody CompleteOrderDTO dto,
                                        Authentication authentication) {
        return Result.ok(workOrderService.complete(id, currentUserId(authentication), dto));
    }

    /** 驳回工单 */
    @PutMapping("/{id}/reject")
    public Result<WorkOrderVO> reject(@PathVariable Long id,
                                      @RequestBody CompleteOrderDTO dto,
                                      Authentication authentication) {
        return Result.ok(workOrderService.reject(id, currentUserId(authentication), dto));
    }

    /** 分配工单（管理员） */
    @PutMapping("/{id}/assign")
    public Result<WorkOrderVO> assign(@PathVariable Long id,
                                      @RequestParam Long assigneeId,
                                      Authentication authentication) {
        return Result.ok(workOrderService.assign(id, assigneeId, currentUserId(authentication)));
    }

    /** 更新工单状态 */
    @PutMapping("/{id}/status")
    public Result<WorkOrderVO> updateStatus(@PathVariable Long id,
                                            @RequestParam String status) {
        return Result.ok(workOrderService.updateStatus(id, status));
    }

    // ==================== 评价 ====================

    /** 评价工单 */
    @PutMapping("/{id}/rating")
    public Result<WorkOrderVO> rate(@PathVariable Long id,
                                    @Valid @RequestBody RatingDTO dto,
                                    Authentication authentication) {
        return Result.ok(workOrderService.rate(id, currentUserId(authentication), dto));
    }

    // ==================== 留言 ====================

    /** 添加工单留言 */
    @PostMapping("/{id}/comments")
    public Result<CommentVO> addComment(@PathVariable Long id,
                                        @Valid @RequestBody AddCommentDTO dto,
                                        Authentication authentication) {
        return Result.ok(workOrderService.addComment(id, currentUserId(authentication), dto));
    }

    // ==================== 附件 ====================

    /** 查询工单附件列表 */
    @GetMapping("/{id}/attachments")
    public Result<List<AttachmentVO>> listAttachments(@PathVariable Long id) {
        List<AttachmentVO> list = attachmentRepository.findByWorkOrderIdOrderByCreatedAtAsc(id)
                .stream().map(AttachmentVO::fromWorkOrder).toList();
        return Result.ok(list);
    }

    /** 添加工单附件 */
    @PostMapping("/{id}/attachments")
    public Result<AttachmentVO> addAttachment(@PathVariable Long id,
                                              @RequestBody Map<String, String> body) {
        String fileUrl = body.get("fileUrl");
        String fileName = body.get("fileName");
        Long fileSize = body.get("fileSize") != null ? Long.valueOf(body.get("fileSize")) : null;
        WorkOrderAttachment att = attachmentRepository.save(WorkOrderAttachment.builder()
                .workOrderId(id).fileUrl(fileUrl).fileName(fileName).fileSize(fileSize).build());
        return Result.ok(AttachmentVO.fromWorkOrder(att));
    }

    /** 删除工单附件 */
    @DeleteMapping("/{id}/attachments/{attId}")
    public Result<Void> deleteAttachment(@PathVariable Long id, @PathVariable Long attId) {
        attachmentRepository.findById(attId).ifPresent(att -> {
            fileStorageService.delete(att.getFileUrl());
            attachmentRepository.delete(att);
        });
        return Result.ok();
    }
}
