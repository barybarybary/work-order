package com.itheima.workorder1.approval.business.contract.repository;

import com.itheima.workorder1.approval.business.contract.entity.ContractRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ContractRequestRepository extends JpaRepository<ContractRequest, Long> {

    Page<ContractRequest> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);

    Optional<ContractRequest> findByApprovalInstanceId(Long approvalInstanceId);
}
