package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.KnowledgeAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KnowledgeAttachmentRepository extends JpaRepository<KnowledgeAttachment, Long> {

    List<KnowledgeAttachment> findByArticleIdOrderByCreatedAtAsc(Long articleId);

    void deleteByArticleId(Long articleId);
}
