package com.itheima.workorder1.approval.business.expense.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseReportDTO {

    @NotNull(message = "模板ID不能为空")
    private Long templateId;

    @NotBlank(message = "报销类别不能为空")
    private String category;

    @NotNull(message = "总金额不能为空")
    private BigDecimal totalAmount;

    private String description;

    @NotEmpty(message = "费用明细不能为空")
    @Valid
    private List<ExpenseItemDTO> items;
}
