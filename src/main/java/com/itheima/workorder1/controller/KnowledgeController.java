package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.AttachmentVO;
import com.itheima.workorder1.dto.KnowledgeArticleVO;
import com.itheima.workorder1.repository.KnowledgeAttachmentRepository;
import com.itheima.workorder1.service.KnowledgeService;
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
 * 知识库 Controller（公开接口）
 */
@Slf4j
@RestController
@RequestMapping("/api/knowledge/articles")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;
    private final KnowledgeAttachmentRepository attachmentRepository;

    /** 查询已发布文章列表 */
    @GetMapping
    public Result<PageResult<KnowledgeArticleVO>> list(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(knowledgeService.findPublished(pageable, category, keyword));
    }

    /** 文章详情 */
    @GetMapping("/{id}")
    public Result<KnowledgeArticleVO> detail(@PathVariable Long id,
                                              Authentication authentication) {
        Long userId = authentication != null ? (Long) authentication.getPrincipal() : null;
        return Result.ok(knowledgeService.findById(id, userId));
    }

    /** 文章附件列表 */
    @GetMapping("/{id}/attachments")
    public Result<List<AttachmentVO>> listAttachments(@PathVariable Long id) {
        List<AttachmentVO> list = attachmentRepository.findByArticleIdOrderByCreatedAtAsc(id)
                .stream().map(AttachmentVO::fromKnowledge).toList();
        return Result.ok(list);
    }

    /** 点赞/取消点赞 */
    @PostMapping("/{id}/like")
    public Result<Map<String, Object>> like(@PathVariable Long id,
                                             Authentication authentication) {
        boolean liked = knowledgeService.toggleLike(id, (Long) authentication.getPrincipal());
        return Result.ok(Map.of("liked", liked));
    }
}
