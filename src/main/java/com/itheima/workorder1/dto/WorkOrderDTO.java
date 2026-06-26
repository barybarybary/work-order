package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 工单创建/更新请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkOrderDTO {

    @NotBlank(message = "工单标题不能为空")
    @Size(max = 200, message = "标题长度不能超过200个字符")
    private String title;

    private String content;

    /** 优先级: LOW / MEDIUM / HIGH / URGENT */
    private String priority;

    /** 工单类型 */
    private String type;

    /** 处理人 ID */
    private Long assigneeId;
}
