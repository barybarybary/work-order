package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.AttachmentVO;
import com.itheima.workorder1.dto.KnowledgeArticleDTO;
import com.itheima.workorder1.dto.KnowledgeArticleVO;
import com.itheima.workorder1.entity.KnowledgeAttachment;
import com.itheima.workorder1.repository.KnowledgeAttachmentRepository;
import com.itheima.workorder1.service.FileStorageService;
import com.itheima.workorder1.service.KnowledgeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 知识库管理 Controller（后台接口）
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/knowledge")
@RequiredArgsConstructor
public class KnowledgeAdminController {

    private final KnowledgeService knowledgeService;
    private final KnowledgeAttachmentRepository attachmentRepository;
    private final FileStorageService fileStorageService;

    /** 管理端分页查询所有文章 */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public Result<PageResult<KnowledgeArticleVO>> list(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(knowledgeService.findAll(pageable, category, status));
    }

    /** 创建文章 */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public Result<KnowledgeArticleVO> create(@Valid @RequestBody KnowledgeArticleDTO dto,
                                              Authentication authentication) {
        return Result.ok(knowledgeService.create(dto, (Long) authentication.getPrincipal()));
    }

    /** 更新文章 */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public Result<KnowledgeArticleVO> update(@PathVariable Long id,
                                              @Valid @RequestBody KnowledgeArticleDTO dto,
                                              Authentication authentication) {
        return Result.ok(knowledgeService.update(id, dto, (Long) authentication.getPrincipal()));
    }

    /** 删除文章 */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                                Authentication authentication) {
        knowledgeService.delete(id, (Long) authentication.getPrincipal());
        return Result.ok();
    }

    // ==================== 附件管理 ====================

    /** 添加附件 */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/attachments")
    public Result<AttachmentVO> addAttachment(@PathVariable Long id,
                                              @RequestBody Map<String, String> body) {
        String fileUrl = body.get("fileUrl");
        String fileName = body.get("fileName");
        Long fileSize = body.get("fileSize") != null ? Long.valueOf(body.get("fileSize")) : null;
        KnowledgeAttachment att = attachmentRepository.save(KnowledgeAttachment.builder()
                .articleId(id).fileUrl(fileUrl).fileName(fileName).fileSize(fileSize).build());
        return Result.ok(AttachmentVO.fromKnowledge(att));
    }

    /** 查询文章附件列表 */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}/attachments")
    public Result<List<AttachmentVO>> listAttachments(@PathVariable Long id) {
        List<KnowledgeAttachment> atts = attachmentRepository.findByArticleIdOrderByCreatedAtAsc(id);
        return Result.ok(atts.stream().map(AttachmentVO::fromKnowledge).toList());
    }

    /** 删除附件 */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}/attachments/{attId}")
    public Result<Void> deleteAttachment(@PathVariable Long id, @PathVariable Long attId) {
        attachmentRepository.findById(attId).ifPresent(att -> {
            fileStorageService.delete(att.getFileUrl());
            attachmentRepository.delete(att);
        });
        return Result.ok();
    }
}
