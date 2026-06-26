package com.itheima.workorder1.approval.business.seal.repository;

import com.itheima.workorder1.approval.business.seal.entity.SealRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SealRequestRepository extends JpaRepository<SealRequest, Long> {
    Page<SealRequest> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);
}
