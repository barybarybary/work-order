package com.itheima.workorder1.approval.business.overtime.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data @NoArgsConstructor @AllArgsConstructor
public class OvertimeRequestDTO {
    @NotNull private Long templateId;
    @NotNull private LocalDate overtimeDate;
    @NotBlank private String startTime;
    @NotBlank private String endTime;
    @NotNull private Double hours;
    private String reason;
}
