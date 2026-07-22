package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 部门 Repository
 */
@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    /** 查子部门 */
    List<Department> findByParentIdOrderBySortOrderAsc(Long parentId);

    /** 根部门（parentId 为 null） */
    List<Department> findByParentIdIsNullOrderBySortOrderAsc();

    /** 按启用状态查 */
    List<Department> findByStatusOrderBySortOrderAsc(String status);

    /** 按名称查 */
    Optional<Department> findByName(String name);
}
