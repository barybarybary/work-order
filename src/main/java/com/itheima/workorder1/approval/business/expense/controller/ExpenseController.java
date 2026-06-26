package com.itheima.workorder1.approval.business.expense.controller;

import com.itheima.workorder1.approval.business.expense.dto.ExpenseReportDTO;
import com.itheima.workorder1.approval.business.expense.dto.ExpenseReportVO;
import com.itheima.workorder1.approval.business.expense.service.ExpenseReportService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/expense")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseReportService expenseService;

    private Long currentUserId(Authentication auth) {
        return (Long) auth.getPrincipal();
    }

    /** 提交报销申请 */
    @PostMapping("/reports")
    public Result<ExpenseReportVO> submit(@Valid @RequestBody ExpenseReportDTO dto,
                                           Authentication authentication) {
        return Result.ok(expenseService.submit(dto, currentUserId(authentication)));
    }

    /** 我的报销列表 */
    @GetMapping("/reports")
    public Result<PageResult<ExpenseReportVO>> myReports(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            Authentication authentication) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return Result.ok(expenseService.findMyReports(currentUserId(authentication), pageable));
    }

    /** 报销详情（含费用明细和审批进度） */
    @GetMapping("/reports/{id}")
    public Result<ExpenseReportVO> detail(@PathVariable Long id,
                                           Authentication authentication) {
        return Result.ok(expenseService.findById(id, currentUserId(authentication)));
    }
}
