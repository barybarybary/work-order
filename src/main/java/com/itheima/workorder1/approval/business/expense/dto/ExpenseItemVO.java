package com.itheima.workorder1.approval.business.expense.dto;

import com.itheima.workorder1.approval.business.expense.entity.ExpenseItem;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseItemVO {

    private Long id;
    private Long reportId;
    private String itemName;
    private BigDecimal amount;
    private String receiptUrl;
    private LocalDateTime createdAt;

    public static ExpenseItemVO fromEntity(ExpenseItem item) {
        ExpenseItemVO vo = new ExpenseItemVO();
        vo.setId(item.getId());
        vo.setReportId(item.getReportId());
        vo.setItemName(item.getItemName());
        vo.setAmount(item.getAmount());
        vo.setReceiptUrl(item.getReceiptUrl());
        vo.setCreatedAt(item.getCreatedAt());
        return vo;
    }
}
