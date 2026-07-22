package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.Department;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 部门响应 VO（含子部门树）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentVO {

    private Long id;
    private String name;
    private Long parentId;
    private String parentName;
    private String description;
    private Integer sortOrder;
    private String status;
    private Long memberCount;
    private List<DepartmentVO> children;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static DepartmentVO fromEntity(Department d) {
        return DepartmentVO.builder()
                .id(d.getId())
                .name(d.getName())
                .parentId(d.getParentId())
                .description(d.getDescription())
                .sortOrder(d.getSortOrder())
                .status(d.getStatus())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .build();
    }
}
