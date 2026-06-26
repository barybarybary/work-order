package com.itheima.workorder1.approval.business.purchase.service;

import com.itheima.workorder1.approval.business.purchase.dto.PurchaseRequestDTO;
import com.itheima.workorder1.approval.business.purchase.dto.PurchaseRequestVO;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

public interface PurchaseRequestService {
    PurchaseRequestVO submit(PurchaseRequestDTO dto, Long applicantId);
    PageResult<PurchaseRequestVO> findMyPurchases(Long applicantId, Pageable pageable);
    PurchaseRequestVO findById(Long id, Long currentUserId);
}
