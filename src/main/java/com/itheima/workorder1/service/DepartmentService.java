package com.itheima.workorder1.service;

import com.itheima.workorder1.dto.DepartmentDTO;
import com.itheima.workorder1.dto.DepartmentVO;

import java.util.List;

/**
 * 部门 Service 接口
 */
public interface DepartmentService {

    /** 获取部门树 */
    List<DepartmentVO> getTree();

    /** 获取所有启用部门（平铺） */
    List<DepartmentVO> getAllEnabled();

    /** 创建 */
    DepartmentVO create(DepartmentDTO dto);

    /** 更新 */
    DepartmentVO update(Long id, DepartmentDTO dto);

    /** 删除（有子部门或员工时拦截） */
    void delete(Long id);

    /** 启停用 */
    DepartmentVO toggleStatus(Long id);
}
