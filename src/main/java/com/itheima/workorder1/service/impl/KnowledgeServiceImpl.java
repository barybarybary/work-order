package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.AttachmentVO;
import com.itheima.workorder1.dto.KnowledgeArticleDTO;
import com.itheima.workorder1.dto.KnowledgeArticleVO;
import com.itheima.workorder1.entity.KnowledgeArticle;
import com.itheima.workorder1.entity.KnowledgeLike;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.KnowledgeArticleRepository;
import com.itheima.workorder1.repository.KnowledgeAttachmentRepository;
import com.itheima.workorder1.repository.KnowledgeLikeRepository;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.service.KnowledgeService;
import com.itheima.workorder1.service.OperationLogService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识库 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeServiceImpl implements KnowledgeService {

    private final KnowledgeArticleRepository articleRepository;
    private final KnowledgeLikeRepository likeRepository;
    private final UserRepository userRepository;
    private final OperationLogService operationLogService;
    private final KnowledgeAttachmentRepository attachmentRepository;

    @Override
    public PageResult<KnowledgeArticleVO> findPublished(Pageable pageable, String category, String keyword) {
        Specification<KnowledgeArticle> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), "PUBLISHED"));
            if (category != null && !category.isEmpty()) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (keyword != null && !keyword.isEmpty()) {
                predicates.add(cb.like(root.get("title"), "%" + keyword + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<KnowledgeArticle> page = articleRepository.findAll(spec, pageable);
        Set<Long> authorIds = page.getContent().stream().map(KnowledgeArticle::getAuthorId).collect(Collectors.toSet());
        Map<Long, String> userNames = getUserNames(authorIds);
        return PageResult.of(page.map(a -> toVO(a, userNames, null)));
    }

    @Override
    @Transactional
    public KnowledgeArticleVO findById(Long id, Long userId) {
        KnowledgeArticle article = articleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("文章不存在: id=" + id));

        // 阅读数+1
        article.setViewCount(article.getViewCount() + 1);
        article = articleRepository.save(article);

        Map<Long, String> userNames = getUserNames(Set.of(article.getAuthorId()));
        KnowledgeArticleVO vo = toVO(article, userNames, userId);

        // 加载附件
        vo.setAttachments(attachmentRepository.findByArticleIdOrderByCreatedAtAsc(id)
                .stream().map(AttachmentVO::fromKnowledge).toList());

        return vo;
    }

    @Override
    @Transactional
    public boolean toggleLike(Long articleId, Long userId) {
        KnowledgeArticle article = articleRepository.findById(articleId)
                .orElseThrow(() -> new RuntimeException("文章不存在: id=" + articleId));

        Optional<KnowledgeLike> existing = likeRepository.findByArticleIdAndUserId(articleId, userId);
        if (existing.isPresent()) {
            // 取消点赞
            likeRepository.delete(existing.get());
            article.setLikeCount(Math.max(0, article.getLikeCount() - 1));
            articleRepository.save(article);
            return false;
        } else {
            // 点赞
            likeRepository.save(KnowledgeLike.builder()
                    .articleId(articleId)
                    .userId(userId)
                    .build());
            article.setLikeCount(article.getLikeCount() + 1);
            articleRepository.save(article);
            return true;
        }
    }

    @Override
    public PageResult<KnowledgeArticleVO> findAll(Pageable pageable, String category, String status) {
        Specification<KnowledgeArticle> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (category != null && !category.isEmpty()) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<KnowledgeArticle> page = articleRepository.findAll(spec, pageable);
        Set<Long> authorIds = page.getContent().stream().map(KnowledgeArticle::getAuthorId).collect(Collectors.toSet());
        Map<Long, String> userNames = getUserNames(authorIds);
        return PageResult.of(page.map(a -> toVO(a, userNames, null)));
    }

    @Override
    @Transactional
    public KnowledgeArticleVO create(KnowledgeArticleDTO dto, Long authorId) {
        KnowledgeArticle article = KnowledgeArticle.builder()
                .title(dto.getTitle())
                .content(dto.getContent())
                .summary(dto.getSummary())
                .category(dto.getCategory())
                .status(dto.getStatus() != null ? dto.getStatus() : "PUBLISHED")
                .authorId(authorId)
                .viewCount(0)
                .likeCount(0)
                .build();
        article = articleRepository.save(article);
        operationLogService.log(authorId, getUsername(authorId), "CREATE_ARTICLE", "KNOWLEDGE", article.getId(), "创建文章【" + article.getTitle() + "】");
        log.info("知识库文章创建: id={}, title={}", article.getId(), article.getTitle());
        return toVO(article, getUserNames(Set.of(article.getAuthorId())), null);
    }

    @Override
    @Transactional
    public KnowledgeArticleVO update(Long id, KnowledgeArticleDTO dto, Long operatorId) {
        KnowledgeArticle article = articleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("文章不存在: id=" + id));

        if (dto.getTitle() != null) article.setTitle(dto.getTitle());
        if (dto.getContent() != null) article.setContent(dto.getContent());
        if (dto.getSummary() != null) article.setSummary(dto.getSummary());
        if (dto.getCategory() != null) article.setCategory(dto.getCategory());
        if (dto.getStatus() != null) article.setStatus(dto.getStatus());

        article = articleRepository.save(article);
        operationLogService.log(operatorId, getUsername(operatorId), "UPDATE_ARTICLE", "KNOWLEDGE", article.getId(), "更新文章【" + article.getTitle() + "】");
        log.info("知识库文章更新: id={}", article.getId());
        return toVO(article, getUserNames(Set.of(article.getAuthorId())), null);
    }

    @Override
    @Transactional
    public void delete(Long id, Long operatorId) {
        if (!articleRepository.existsById(id)) {
            throw new RuntimeException("文章不存在: id=" + id);
        }
        // 同时删除点赞记录
        operationLogService.log(operatorId, getUsername(operatorId), "DELETE_ARTICLE", "KNOWLEDGE", id, "删除文章: id=" + id);
        likeRepository.deleteByArticleId(id);
        articleRepository.deleteById(id);
        log.info("知识库文章删除: id={}", id);
    }

    // ==================== 内部方法 ====================

    /** 批量查用户名（只查需要的ID） */
    private Map<Long, String> getUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) return Collections.emptyMap();
        return userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
    }

    private KnowledgeArticleVO toVO(KnowledgeArticle a, Map<Long, String> userNames, Long currentUserId) {
        KnowledgeArticleVO vo = KnowledgeArticleVO.fromEntity(a);
        vo.setAuthorName(userNames.getOrDefault(a.getAuthorId(), "未知"));
        if (currentUserId != null) {
            vo.setLikedByMe(likeRepository.findByArticleIdAndUserId(a.getId(), currentUserId).isPresent());
        }
        return vo;
    }

    private String getUsername(Long userId) {
        if (userId == null) return null;
        return userRepository.findById(userId).map(User::getUsername).orElse(null);
    }
}
