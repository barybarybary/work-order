package com.itheima.workorder1.approval.business.expense.repository;

import com.itheima.workorder1.approval.business.expense.entity.ExpenseReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExpenseReportRepository extends JpaRepository<ExpenseReport, Long> {

    Page<ExpenseReport> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);

    Optional<ExpenseReport> findByApprovalInstanceId(Long approvalInstanceId);
}
