package com.itheima.workorder1.approval.controller;

import com.itheima.workorder1.approval.dto.*;
import com.itheima.workorder1.approval.service.ApprovalAdminService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 审批管理控制器（管理端）
 * API 前缀: /api/admin/approval
 * 所有接口限 ADMIN 角色
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/approval")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ApprovalAdminController {

    private final ApprovalAdminService approvalAdminService;

    // ==================== 模板管理 ====================

    /** 模板列表 */
    @GetMapping("/templates")
    public Result<PageResult<ApprovalTemplateVO>> listTemplates(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(approvalAdminService.listTemplates(pageable, category, status));
    }

    /** 模板详情（含节点列表） */
    @GetMapping("/templates/{id}")
    public Result<ApprovalTemplateVO> getTemplate(@PathVariable Long id) {
        return Result.ok(approvalAdminService.getTemplateDetail(id));
    }

    /** 创建模板 */
    @PostMapping("/templates")
    public Result<ApprovalTemplateVO> createTemplate(@Valid @RequestBody ApprovalTemplateDTO dto) {
        return Result.ok(approvalAdminService.createTemplate(dto));
    }

    /** 更新模板 */
    @PutMapping("/templates/{id}")
    public Result<ApprovalTemplateVO> updateTemplate(@PathVariable Long id,
                                                      @Valid @RequestBody ApprovalTemplateDTO dto) {
        return Result.ok(approvalAdminService.updateTemplate(id, dto));
    }

    /** 删除模板 */
    @DeleteMapping("/templates/{id}")
    public Result<Void> deleteTemplate(@PathVariable Long id) {
        approvalAdminService.deleteTemplate(id);
        return Result.ok();
    }

    // ==================== 节点管理 ====================

    /** 节点列表 */
    @GetMapping("/templates/{templateId}/nodes")
    public Result<List<ApprovalNodeVO>> listNodes(@PathVariable Long templateId) {
        return Result.ok(approvalAdminService.listNodes(templateId));
    }

    /** 添加节点 */
    @PostMapping("/templates/{templateId}/nodes")
    public Result<ApprovalNodeVO> createNode(@PathVariable Long templateId,
                                              @Valid @RequestBody ApprovalNodeDTO dto) {
        return Result.ok(approvalAdminService.createNode(templateId, dto));
    }

    /** 编辑节点 */
    @PutMapping("/templates/{templateId}/nodes/{nodeId}")
    public Result<ApprovalNodeVO> updateNode(@PathVariable Long templateId,
                                              @PathVariable Long nodeId,
                                              @Valid @RequestBody ApprovalNodeDTO dto) {
        return Result.ok(approvalAdminService.updateNode(templateId, nodeId, dto));
    }

    /** 删除节点（软删除） */
    @DeleteMapping("/templates/{templateId}/nodes/{nodeId}")
    public Result<Void> deleteNode(@PathVariable Long templateId,
                                   @PathVariable Long nodeId) {
        approvalAdminService.deleteNode(templateId, nodeId);
        return Result.ok();
    }
}
