package com.itheima.workorder1.service;

import com.itheima.workorder1.dto.WorkOrderTypeDTO;
import com.itheima.workorder1.dto.WorkOrderTypeVO;

import java.util.List;

/**
 * 工单类型 Service 接口
 */
public interface WorkOrderTypeService {

    /** 查询所有类型 */
    List<WorkOrderTypeVO> findAll();

    /** 查询所有启用的类型 */
    List<WorkOrderTypeVO> findEnabled();

    /** 根据用户部门查询可见的工单类型 */
    List<WorkOrderTypeVO> findByUserDept(Long userId);

    /** 创建类型 */
    WorkOrderTypeVO create(WorkOrderTypeDTO dto);

    /** 更新类型 */
    WorkOrderTypeVO update(Long id, WorkOrderTypeDTO dto);

    /** 切换启用/禁用状态 */
    WorkOrderTypeVO toggleStatus(Long id);

    /** 删除类型 */
    void delete(Long id);
}
