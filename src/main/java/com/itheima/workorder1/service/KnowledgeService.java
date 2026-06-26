package com.itheima.workorder1.service;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.KnowledgeArticleDTO;
import com.itheima.workorder1.dto.KnowledgeArticleVO;
import org.springframework.data.domain.Pageable;

/**
 * 知识库 Service 接口
 */
public interface KnowledgeService {

    // ===== 公开接口 =====

    /** 分页查询已发布文章 */
    PageResult<KnowledgeArticleVO> findPublished(Pageable pageable, String category, String keyword);

    /** 文章详情（阅读数+1） */
    KnowledgeArticleVO findById(Long id, Long userId);

    /** 点赞/取消点赞 */
    boolean toggleLike(Long articleId, Long userId);

    // ===== 管理后台接口 =====

    /** 分页查询所有文章（含草稿） */
    PageResult<KnowledgeArticleVO> findAll(Pageable pageable, String category, String status);

    /** 创建文章 */
    KnowledgeArticleVO create(KnowledgeArticleDTO dto, Long authorId);

    /** 更新文章 */
    KnowledgeArticleVO update(Long id, KnowledgeArticleDTO dto, Long operatorId);

    /** 删除文章 */
    void delete(Long id, Long operatorId);
}
