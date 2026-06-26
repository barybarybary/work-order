package com.itheima.workorder1.approval.repository;

import com.itheima.workorder1.approval.entity.ApprovalNode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 审批节点 Repository
 */
@Repository
public interface ApprovalNodeRepository extends JpaRepository<ApprovalNode, Long> {

    /**
     * 查询模板下所有未删除的节点，按顺序排序
     */
    List<ApprovalNode> findByTemplateIdAndIsDeletedFalseOrderBySequenceOrderAsc(Long templateId);

    /**
     * 查询模板下指定序号且未删除的节点
     */
    List<ApprovalNode> findByTemplateIdAndSequenceOrderAndIsDeletedFalse(Long templateId, Integer sequenceOrder);

    /**
     * 逻辑删除模板下的所有节点（将 is_deleted 置为 true）
     */
    @Modifying
    @Query("UPDATE ApprovalNode n SET n.isDeleted = true WHERE n.templateId = :templateId")
    int softDeleteByTemplateId(@Param("templateId") Long templateId);
}
