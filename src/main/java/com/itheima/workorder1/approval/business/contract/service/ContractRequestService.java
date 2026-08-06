package com.itheima.workorder1.approval.business.contract.service;

import com.itheima.workorder1.approval.business.contract.dto.ContractRequestDTO;
import com.itheima.workorder1.approval.business.contract.dto.ContractRequestVO;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

public interface ContractRequestService {

    ContractRequestVO submit(ContractRequestDTO dto, Long applicantId);

    PageResult<ContractRequestVO> findMyContracts(Long applicantId, Pageable pageable);

    PageResult<ContractRequestVO> findAll(Pageable pageable, String status);

    ContractRequestVO findById(Long id, Long currentUserId);
}
