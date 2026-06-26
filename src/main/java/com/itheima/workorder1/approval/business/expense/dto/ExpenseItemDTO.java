package com.itheima.workorder1.approval.business.expense.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseItemDTO {

    @NotBlank(message = "费用项名称不能为空")
    private String itemName;

    @NotNull(message = "金额不能为空")
    private BigDecimal amount;

    private String receiptUrl;
}
