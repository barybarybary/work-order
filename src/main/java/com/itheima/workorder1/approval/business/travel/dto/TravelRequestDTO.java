package com.itheima.workorder1.approval.business.travel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data @NoArgsConstructor @AllArgsConstructor
public class TravelRequestDTO {
    @NotNull private Long templateId;
    @NotBlank private String destination;
    @NotNull private LocalDate startDate;
    @NotNull private LocalDate endDate;
    @NotNull private Double days;
    private BigDecimal budget;
    private String reason;
}
