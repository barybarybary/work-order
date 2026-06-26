package com.itheima.workorder1.approval.business.expense.repository;

import com.itheima.workorder1.approval.business.expense.entity.ExpenseItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExpenseItemRepository extends JpaRepository<ExpenseItem, Long> {

    List<ExpenseItem> findByReportIdOrderByCreatedAtAsc(Long reportId);

    void deleteByReportId(Long reportId);
}
