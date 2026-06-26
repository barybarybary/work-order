package com.itheima.workorder1.approval.business.travel.service;

import com.itheima.workorder1.approval.business.travel.dto.TravelRequestDTO;
import com.itheima.workorder1.approval.business.travel.dto.TravelRequestVO;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

public interface TravelRequestService {
    TravelRequestVO submit(TravelRequestDTO dto, Long applicantId);
    PageResult<TravelRequestVO> findMyTravels(Long applicantId, Pageable pageable);
    TravelRequestVO findById(Long id, Long currentUserId);
}
