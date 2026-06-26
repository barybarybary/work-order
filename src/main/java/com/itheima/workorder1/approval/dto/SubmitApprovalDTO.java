package com.itheima.workorder1.approval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 提交审批请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubmitApprovalDTO {

    /** 模板ID */
    @NotNull(message = "模板ID不能为空")
    private Long templateId;

    /** 审批标题 */
    @NotBlank(message = "审批标题不能为空")
    @Size(max = 200, message = "标题长度不能超过200个字符")
    private String title;

    /** 表单数据（JSON字符串，申请人填写的字段值） */
    private String formData;
}
