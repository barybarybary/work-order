package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 工单留言 Repository
 */
@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    /** 根据工单ID查询所有留言，按时间正序 */
    List<Comment> findByWorkOrderIdOrderByCreatedAtAsc(Long workOrderId);

    /** 根据工单ID分页查询 */
    Page<Comment> findByWorkOrderId(Long workOrderId, Pageable pageable);
}
