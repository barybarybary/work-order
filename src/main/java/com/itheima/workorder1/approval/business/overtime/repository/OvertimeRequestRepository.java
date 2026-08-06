package com.itheima.workorder1.approval.business.overtime.repository;

import com.itheima.workorder1.approval.business.overtime.entity.OvertimeRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface OvertimeRequestRepository extends JpaRepository<OvertimeRequest, Long>, JpaSpecificationExecutor<OvertimeRequest> {
    Page<OvertimeRequest> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);
}
