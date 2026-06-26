package com.itheima.workorder1.service;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.*;
import org.springframework.data.domain.Pageable;

/**
 * 工单 Service 接口
 */
public interface WorkOrderService {

    /** 创建工单 */
    WorkOrderVO create(WorkOrderDTO dto, Long creatorId);

    /** 根据 ID 查询详情（含留言和流转记录） */
    WorkOrderVO findById(Long orderId, Long currentUserId, String currentRole, String currentDept);

    /** 分页查询工单（支持多条件筛选 + 部门隔离） */
    PageResult<WorkOrderVO> findAll(Pageable pageable, String status, String priority,
                                    String type, Long creatorId, Long assigneeId, String keyword,
                                    Long currentUserId, String currentRole, String currentDept);

    /** 根据创建人分页查询 */
    PageResult<WorkOrderVO> findByCreatorId(Long creatorId, Pageable pageable);

    /** 根据处理人分页查询 */
    PageResult<WorkOrderVO> findByAssigneeId(Long assigneeId, Pageable pageable);

    /** 根据状态分页查询 */
    PageResult<WorkOrderVO> findByStatus(String status, Pageable pageable);

    /** 接单 */
    WorkOrderVO accept(Long orderId, Long engineerId);

    /** 完成工单（填写处理方案） */
    WorkOrderVO complete(Long orderId, Long operatorId, CompleteOrderDTO dto);

    /** 驳回工单 */
    WorkOrderVO reject(Long orderId, Long operatorId, CompleteOrderDTO dto);

    /** 评价工单 */
    WorkOrderVO rate(Long orderId, Long userId, RatingDTO dto);

    /** 分配处理人 */
    WorkOrderVO assign(Long orderId, Long assigneeId, Long operatorId);

    /** 更新工单状态 */
    WorkOrderVO updateStatus(Long orderId, String status);

    /** 更新工单内容 */
    WorkOrderVO update(Long orderId, WorkOrderDTO dto);

    /** 添加留言 */
    CommentVO addComment(Long orderId, Long userId, AddCommentDTO dto);

    /** 删除工单 */
    void delete(Long orderId);

    /** 获取用户信息（用于权限判断） */
    UserVO getUserInfo(Long userId);
}
