package com.itheima.workorder1.approval.business.travel.repository;

import com.itheima.workorder1.approval.business.travel.entity.TravelRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface TravelRequestRepository extends JpaRepository<TravelRequest, Long>, JpaSpecificationExecutor<TravelRequest> {
    Page<TravelRequest> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);
}
