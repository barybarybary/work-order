package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.WorkOrderType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 工单类型 Repository
 */
@Repository
public interface WorkOrderTypeRepository extends JpaRepository<WorkOrderType, Long> {

    /** 按排序号查询所有启用的类型 */
    List<WorkOrderType> findByStatusOrderBySortOrderAsc(String status);

    /** 按排序号查询所有类型 */
    List<WorkOrderType> findAllByOrderBySortOrderAsc();
}
