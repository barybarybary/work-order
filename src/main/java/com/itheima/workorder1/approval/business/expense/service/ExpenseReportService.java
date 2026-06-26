package com.itheima.workorder1.approval.business.expense.service;

import com.itheima.workorder1.approval.business.expense.dto.ExpenseReportDTO;
import com.itheima.workorder1.approval.business.expense.dto.ExpenseReportVO;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

public interface ExpenseReportService {

    /** 提交报销申请 */
    ExpenseReportVO submit(ExpenseReportDTO dto, Long applicantId);

    /** 我的报销列表 */
    PageResult<ExpenseReportVO> findMyReports(Long applicantId, Pageable pageable);

    /** 报销详情（含费用明细和审批进度） */
    ExpenseReportVO findById(Long id, Long currentUserId);
}
