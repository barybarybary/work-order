package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.WorkOrderReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 工单报表 Repository
 */
@Repository
public interface WorkOrderReportRepository extends JpaRepository<WorkOrderReport, Long> {

    /** 按创建人分页查询（最新在前） */
    Page<WorkOrderReport> findByCreatorIdOrderByCreatedAtDesc(Long creatorId, Pageable pageable);

    /** 按范围分页查询（最新在前） */
    Page<WorkOrderReport> findByScopeOrderByCreatedAtDesc(String scope, Pageable pageable);

    /** 全部分页查询（最新在前） */
    Page<WorkOrderReport> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
