package com.itheima.workorder1.approval.business.seal.service;

import com.itheima.workorder1.approval.business.seal.dto.SealRequestDTO;
import com.itheima.workorder1.approval.business.seal.dto.SealRequestVO;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

public interface SealRequestService {
    SealRequestVO submit(SealRequestDTO dto, Long applicantId);
    PageResult<SealRequestVO> findMySeals(Long applicantId, Pageable pageable);
    /** 管理员：查看全部用章记录 */
    PageResult<SealRequestVO> findAllSeals(Pageable pageable, String keyword, String status);
    SealRequestVO findById(Long id, Long currentUserId);
}
