package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.KnowledgeArticle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * 知识库文章 Repository
 */
@Repository
public interface KnowledgeArticleRepository extends JpaRepository<KnowledgeArticle, Long>,
        JpaSpecificationExecutor<KnowledgeArticle> {

    /** 根据状态分页查询 */
    Page<KnowledgeArticle> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    /** 根据分类和状态分页查询 */
    Page<KnowledgeArticle> findByCategoryAndStatusOrderByCreatedAtDesc(String category, String status, Pageable pageable);

    /** 根据作者ID分页查询 */
    Page<KnowledgeArticle> findByAuthorIdOrderByCreatedAtDesc(Long authorId, Pageable pageable);
}
