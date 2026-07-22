package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 部门创建/编辑 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentDTO {

    @NotBlank(message = "部门名称不能为空")
    private String name;

    private Long parentId;
    private String description;
    private Integer sortOrder;
}
