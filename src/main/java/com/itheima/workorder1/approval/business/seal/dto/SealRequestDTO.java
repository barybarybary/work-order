package com.itheima.workorder1.approval.business.seal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class SealRequestDTO {
    @NotNull private Long templateId;
    @NotBlank private String sealType;
    @NotBlank private String purpose;
    private String fileName;
    @NotNull private Integer copies;
    private String remark;
}
