package com.itheima.workorder1.approval.repository;

import com.itheima.workorder1.approval.entity.ApprovalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 审批记录 Repository
 */
@Repository
public interface ApprovalRecordRepository extends JpaRepository<ApprovalRecord, Long> {

    /**
     * 查询某个实例的所有审批记录，按创建时间升序
     */
    List<ApprovalRecord> findByInstanceIdOrderByCreatedAtAsc(Long instanceId);

    /**
     * 查询某个实例某个节点的所有审批记录
     */
    List<ApprovalRecord> findByInstanceIdAndNodeOrderOrderByCreatedAtAsc(Long instanceId, Integer nodeOrder);

    /**
     * 查询某审批人的所有待处理记录（action IS NULL）
     */
    List<ApprovalRecord> findByApproverIdAndActionIsNull(Long approverId);

    /**
     * 查询某审批人的所有已处理记录，按创建时间倒序
     */
    List<ApprovalRecord> findByApproverIdAndActionIsNotNullOrderByCreatedAtDesc(Long approverId);

    /**
     * 检查是否已存在某审批人在某实例某节点的记录
     */
    Optional<ApprovalRecord> findByInstanceIdAndNodeOrderAndApproverId(Long instanceId, Integer nodeOrder, Long approverId);
}
