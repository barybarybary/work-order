package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.WorkOrderHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 工单流转记录 Repository
 */
@Repository
public interface WorkOrderHistoryRepository extends JpaRepository<WorkOrderHistory, Long> {

    /** 根据工单ID查询流转记录，按时间正序 */
    List<WorkOrderHistory> findByWorkOrderIdOrderByCreatedAtAsc(Long workOrderId);

    /** 根据操作人ID分页查询 */
    Page<WorkOrderHistory> findByOperatorId(Long operatorId, Pageable pageable);
}
