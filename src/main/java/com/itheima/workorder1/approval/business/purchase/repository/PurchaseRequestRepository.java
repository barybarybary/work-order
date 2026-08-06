package com.itheima.workorder1.approval.business.purchase.repository;

import com.itheima.workorder1.approval.business.purchase.entity.PurchaseRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long>, JpaSpecificationExecutor<PurchaseRequest> {
    Page<PurchaseRequest> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);
}
