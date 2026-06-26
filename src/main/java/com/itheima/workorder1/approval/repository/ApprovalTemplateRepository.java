package com.itheima.workorder1.approval.repository;

import com.itheima.workorder1.approval.entity.ApprovalTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 审批模板 Repository
 */
@Repository
public interface ApprovalTemplateRepository extends JpaRepository<ApprovalTemplate, Long>, JpaSpecificationExecutor<ApprovalTemplate> {

    /**
     * 按状态查询模板列表
     */
    List<ApprovalTemplate> findByStatusOrderByCreatedAtDesc(String status);
}
