package com.itheima.workorder1.approval.service;

import com.itheima.workorder1.approval.dto.*;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

import java.util.Map;
import java.util.Set;

/**
 * 审批服务接口（用户端）
 */
public interface ApprovalService {

    /** 提交审批 */
    ApprovalInstanceVO submit(SubmitApprovalDTO dto, Long applicantId);

    /** 查询我的提交记录（分页 + 状态筛选） */
    PageResult<ApprovalInstanceVO> findMyInstances(Long applicantId, Pageable pageable, String status);

    /** 查询审批实例详情（含所有审批记录） */
    ApprovalInstanceVO findById(Long instanceId, Long currentUserId);

    /** 撤回审批（仅 DRAFT 和 APPROVING 状态可撤回） */
    ApprovalInstanceVO withdraw(Long instanceId, Long applicantId);

    /** 查询待我审批的列表 */
    PageResult<ApprovalPendingVO> findPending(Long approverId, Pageable pageable);

    /** 查询我已处理的审批列表 */
    PageResult<ApprovalPendingVO> findProcessed(Long approverId, Pageable pageable);

    /** 审批通过 */
    ApprovalRecordVO approve(Long recordId, ApprovalActionDTO dto, Long approverId);

    /** 审批驳回 */
    ApprovalRecordVO reject(Long recordId, ApprovalActionDTO dto, Long approverId);

    /** 批量查询审批实例状态（contract 模块用） */
    Map<Long, String> findStatusByInstanceIds(Set<Long> instanceIds);
}
