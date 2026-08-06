package com.itheima.workorder1.approval.business.leave.service;

import com.itheima.workorder1.approval.business.leave.dto.LeaveRequestDTO;
import com.itheima.workorder1.approval.business.leave.dto.LeaveRequestVO;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

public interface LeaveRequestService {

    /** 提交请假申请（创建 LeaveRequest + ApprovalInstance） */
    LeaveRequestVO submit(LeaveRequestDTO dto, Long applicantId);

    /** 我的请假列表 */
    PageResult<LeaveRequestVO> findMyLeaves(Long applicantId, Pageable pageable);

    /** 管理员：查看全部请假记录（可选筛选） */
    PageResult<LeaveRequestVO> findAllLeaves(Pageable pageable, String leaveType, String status, String keyword);

    /** 请假详情（含审批进度） */
    LeaveRequestVO findById(Long id, Long currentUserId);
}
