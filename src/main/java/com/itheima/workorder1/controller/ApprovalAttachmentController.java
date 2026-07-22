package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.AttachmentVO;
import com.itheima.workorder1.entity.ApprovalAttachment;
import com.itheima.workorder1.repository.ApprovalAttachmentRepository;
import com.itheima.workorder1.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 审批附件 Controller（通用 · 服务所有审批业务模块）
 * 两段式上传：POST /api/upload 拿 URL → POST /api/approval-attachments 关联
 */
@Slf4j
@RestController
@RequestMapping("/api/approval-attachments")
@RequiredArgsConstructor
public class ApprovalAttachmentController {

    private final ApprovalAttachmentRepository attachmentRepository;
    private final FileStorageService fileStorageService;

    /** 查询某业务实体的附件列表 */
    @GetMapping
    public Result<List<AttachmentVO>> list(@RequestParam String targetType,
                                           @RequestParam Long targetId) {
        List<AttachmentVO> list = attachmentRepository
                .findByTargetTypeAndTargetIdOrderByCreatedAtAsc(targetType, targetId)
                .stream().map(AttachmentVO::fromApproval).collect(Collectors.toList());
        return Result.ok(list);
    }

    /** 关联附件到业务实体 */
    @PostMapping
    public Result<AttachmentVO> add(@RequestBody Map<String, Object> body) {
        String targetType = (String) body.get("targetType");
        Long targetId = Long.valueOf(body.get("targetId").toString());
        String fileUrl = (String) body.get("fileUrl");
        String fileName = body.get("fileName") != null ? body.get("fileName").toString() : null;
        Long fileSize = body.get("fileSize") != null
                ? Long.valueOf(body.get("fileSize").toString()) : null;

        ApprovalAttachment att = attachmentRepository.save(ApprovalAttachment.builder()
                .targetType(targetType)
                .targetId(targetId)
                .fileUrl(fileUrl)
                .fileName(fileName)
                .fileSize(fileSize)
                .build());
        return Result.ok(AttachmentVO.fromApproval(att));
    }

    /** 删除附件（同时删除存储文件） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        ApprovalAttachment att = attachmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("附件不存在"));
        try {
            fileStorageService.delete(att.getFileUrl());
        } catch (Exception e) {
            log.warn("物理文件删除失败: url={}", att.getFileUrl(), e);
        }
        attachmentRepository.delete(att);
        return Result.ok();
    }
}
