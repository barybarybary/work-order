package com.itheima.workorder1.approval.repository;

import com.itheima.workorder1.approval.entity.ApprovalInstance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 审批实例 Repository
 */
@Repository
public interface ApprovalInstanceRepository extends JpaRepository<ApprovalInstance, Long>, JpaSpecificationExecutor<ApprovalInstance> {

    /**
     * 查询某申请人的所有实例，按创建时间倒序
     */
    Page<ApprovalInstance> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);

    /**
     * 按状态查询实例ID列表
     */
    @Query("SELECT a.id FROM ApprovalInstance a WHERE a.status = :status")
    List<Long> findIdsByStatus(@Param("status") String status);

    /**
     * 按状态查询实例
     */
    List<ApprovalInstance> findByStatusOrderByCreatedAtDesc(String status);

    /**
     * 按申请人ID和状态分页查询
     */
    Page<ApprovalInstance> findByApplicantIdAndStatusOrderByCreatedAtDesc(Long applicantId, String status, Pageable pageable);
}
