package com.itheima.workorder1.approval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 审批模板创建/编辑请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalTemplateDTO {

    /** 模板名称 */
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 100, message = "模板名称长度不能超过100个字符")
    private String name;

    /** 模板描述 */
    @Size(max = 500, message = "模板描述长度不能超过500个字符")
    private String description;

    /** 审批类别 */
    @NotBlank(message = "审批类别不能为空")
    private String category;

    /** 模板状态 */
    private String status;

    /** 表单字段定义（JSON Schema 格式） */
    private String formSchema;
}
