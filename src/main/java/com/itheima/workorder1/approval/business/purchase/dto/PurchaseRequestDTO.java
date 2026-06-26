package com.itheima.workorder1.approval.business.purchase.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor
public class PurchaseRequestDTO {
    @NotNull private Long templateId;
    @NotBlank private String category;
    @NotNull private BigDecimal totalAmount;
    private String description;
    @NotEmpty @Valid private List<PurchaseItemDTO> items;
}
