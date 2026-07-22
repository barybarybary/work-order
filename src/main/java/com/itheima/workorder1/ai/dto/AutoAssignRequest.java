package com.itheima.workorder1.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 智能分诊请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AutoAssignRequest {

    @NotBlank(message = "工单标题不能为空")
    private String title;

    /** 工单描述（可选，但提供后分诊更准确） */
    private String content;
}
