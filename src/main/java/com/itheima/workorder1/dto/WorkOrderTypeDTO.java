package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 工单类型创建/更新请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkOrderTypeDTO {

    @NotBlank(message = "类型名称不能为空")
    @Size(max = 50, message = "名称长度不能超过50个字符")
    private String name;

    @Size(max = 200, message = "描述长度不能超过200个字符")
    private String description;

    /** 可见部门（逗号分隔） */
    private String visibleDept;

    /** 默认处理工程师部门 */
    private String engineerDept;

    private Integer sortOrder;
}
