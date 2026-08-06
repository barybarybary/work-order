package com.itheima.workorder1.approval.controller;

import com.itheima.workorder1.approval.dto.*;
import com.itheima.workorder1.approval.entity.ApprovalTemplate;
import com.itheima.workorder1.approval.repository.ApprovalTemplateRepository;
import com.itheima.workorder1.approval.service.ApprovalService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 审批控制器（用户端）
 * API 前缀: /api/approval
 */
@Slf4j
@RestController
@RequestMapping("/api/approval")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;
    private final ApprovalTemplateRepository templateRepository;

    /** 从认证信息中提取当前用户ID */
    private Long currentUserId(Authentication auth) {
        return (Long) auth.getPrincipal();
    }

    /** 提交审批 */
    @PostMapping("/instances")
    public Result<ApprovalInstanceVO> submit(@Valid @RequestBody SubmitApprovalDTO dto,
                                              Authentication authentication) {
        return Result.ok(approvalService.submit(dto, currentUserId(authentication)));
    }

    /** 我的提交列表 */
    @GetMapping("/instances")
    public Result<PageResult<ApprovalInstanceVO>> myInstances(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            Authentication authentication) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(approvalService.findMyInstances(currentUserId(authentication), pageable, status));
    }

    /** 审批详情 */
    @GetMapping("/instances/{id}")
    public Result<ApprovalInstanceVO> detail(@PathVariable Long id,
                                              Authentication authentication) {
        return Result.ok(approvalService.findById(id, currentUserId(authentication)));
    }

    /** 撤回审批 */
    @PutMapping("/instances/{id}/withdraw")
    public Result<ApprovalInstanceVO> withdraw(@PathVariable Long id,
                                                Authentication authentication) {
        return Result.ok(approvalService.withdraw(id, currentUserId(authentication)));
    }

    /** 待我审批 */
    @GetMapping("/pending")
    public Result<PageResult<ApprovalPendingVO>> pending(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            Authentication authentication) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(approvalService.findPending(currentUserId(authentication), pageable));
    }

    /** 我已处理 */
    @GetMapping("/processed")
    public Result<PageResult<ApprovalPendingVO>> processed(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            Authentication authentication) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(approvalService.findProcessed(currentUserId(authentication), pageable));
    }

    /** 审批通过 */
    @PutMapping("/records/{id}/approve")
    public Result<ApprovalRecordVO> approve(@PathVariable Long id,
                                             @RequestBody ApprovalActionDTO dto,
                                             Authentication authentication) {
        return Result.ok(approvalService.approve(id, dto, currentUserId(authentication)));
    }

    /** 审批驳回 */
    @PutMapping("/records/{id}/reject")
    public Result<ApprovalRecordVO> reject(@PathVariable Long id,
                                            @RequestBody ApprovalActionDTO dto,
                                            Authentication authentication) {
        return Result.ok(approvalService.reject(id, dto, currentUserId(authentication)));
    }

    /** 获取可用模板列表（供业务模块选择模板） */
    @GetMapping("/templates")
    public Result<List<Map<String, Object>>> availableTemplates() {
        List<Map<String, Object>> templates = templateRepository.findByStatusOrderByCreatedAtDesc("ENABLED")
                .stream().map(t -> {
                    Map<String, Object> m = new java.util.HashMap<>();
                    m.put("id", t.getId());
                    m.put("name", t.getName());
                    m.put("category", t.getCategory());
                    return m;
                }).collect(Collectors.toList());
        return Result.ok(templates);
    }
}
