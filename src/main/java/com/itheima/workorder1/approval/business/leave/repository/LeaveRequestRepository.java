package com.itheima.workorder1.approval.business.leave.repository;

import com.itheima.workorder1.approval.business.leave.entity.LeaveRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long>,
        JpaSpecificationExecutor<LeaveRequest> {

    Page<LeaveRequest> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);

    Optional<LeaveRequest> findByApprovalInstanceId(Long approvalInstanceId);
}
