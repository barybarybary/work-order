package com.itheima.workorder1.approval.business.contract.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContractRequestDTO {

    @NotNull(message = "模板ID不能为空")
    private Long templateId;

    @NotBlank(message = "合同名称不能为空")
    private String contractTitle;

    @NotBlank(message = "对方公司不能为空")
    private String partyB;

    @NotNull(message = "合同金额不能为空")
    private BigDecimal contractAmount;

    @NotBlank(message = "合同类型不能为空")
    private String contractType;

    private LocalDate startDate;
    private LocalDate endDate;
    private String paymentTerms;
    private String keyClauses;
    private String remark;
    private String contractFile;
}
