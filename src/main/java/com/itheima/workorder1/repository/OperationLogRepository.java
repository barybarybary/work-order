package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.OperationLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * 操作日志 Repository
 */
@Repository
public interface OperationLogRepository extends JpaRepository<OperationLog, Long>,
        JpaSpecificationExecutor<OperationLog> {

    /** 根据用户ID分页查询 */
    Page<OperationLog> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    /** 根据操作模块分页查询 */
    Page<OperationLog> findByModuleOrderByCreatedAtDesc(String module, Pageable pageable);

    /** 根据操作类型分页查询 */
    Page<OperationLog> findByActionOrderByCreatedAtDesc(String action, Pageable pageable);
}
