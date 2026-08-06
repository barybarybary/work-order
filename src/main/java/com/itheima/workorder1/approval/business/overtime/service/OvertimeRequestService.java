package com.itheima.workorder1.approval.business.overtime.service;

import com.itheima.workorder1.approval.business.overtime.dto.OvertimeRequestDTO;
import com.itheima.workorder1.approval.business.overtime.dto.OvertimeRequestVO;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

public interface OvertimeRequestService {
    OvertimeRequestVO submit(OvertimeRequestDTO dto, Long applicantId);
    PageResult<OvertimeRequestVO> findMyOvertimes(Long applicantId, Pageable pageable);
    /** 管理员：查看全部加班记录 */
    PageResult<OvertimeRequestVO> findAllOvertimes(Pageable pageable, String keyword, String status);
    OvertimeRequestVO findById(Long id, Long currentUserId);
}
