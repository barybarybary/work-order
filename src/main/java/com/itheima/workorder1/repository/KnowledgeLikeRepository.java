package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.KnowledgeLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 知识库点赞 Repository
 */
@Repository
public interface KnowledgeLikeRepository extends JpaRepository<KnowledgeLike, Long> {

    /** 查询用户是否已点赞 */
    Optional<KnowledgeLike> findByArticleIdAndUserId(Long articleId, Long userId);

    /** 统计文章点赞数 */
    long countByArticleId(Long articleId);

    /** 取消点赞 */
    void deleteByArticleIdAndUserId(Long articleId, Long userId);

    /** 删除文章的所有点赞记录 */
    void deleteByArticleId(Long articleId);
}
