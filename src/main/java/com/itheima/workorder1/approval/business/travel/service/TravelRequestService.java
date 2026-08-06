package com.itheima.workorder1.approval.business.travel.service;

import com.itheima.workorder1.approval.business.travel.dto.TravelRequestDTO;
import com.itheima.workorder1.approval.business.travel.dto.TravelRequestVO;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

public interface TravelRequestService {
    TravelRequestVO submit(TravelRequestDTO dto, Long applicantId);
    PageResult<TravelRequestVO> findMyTravels(Long applicantId, Pageable pageable);
    /** 管理员：查看全部出差记录 */
    PageResult<TravelRequestVO> findAllTravels(Pageable pageable, String keyword, String status);
    TravelRequestVO findById(Long id, Long currentUserId);
}
