package com.itheima.workorder1.controller;

import com.itheima.workorder1.common.Result;
import com.itheima.workorder1.dto.DepartmentDTO;
import com.itheima.workorder1.dto.DepartmentVO;
import com.itheima.workorder1.service.DepartmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 部门 Controller
 */
@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;

    /** 部门树（所有角色可见） */
    @GetMapping("/tree")
    public Result<List<DepartmentVO>> tree() {
        return Result.ok(departmentService.getTree());
    }

    /** 启用部门列表 */
    @GetMapping
    public Result<List<DepartmentVO>> list() {
        return Result.ok(departmentService.getAllEnabled());
    }

    /** 创建部门 */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<DepartmentVO> create(@Valid @RequestBody DepartmentDTO dto) {
        return Result.ok(departmentService.create(dto));
    }

    /** 更新部门 */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<DepartmentVO> update(@PathVariable Long id, @Valid @RequestBody DepartmentDTO dto) {
        return Result.ok(departmentService.update(id, dto));
    }

    /** 删除部门 */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return Result.ok();
    }

    /** 启停用 */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<DepartmentVO> toggleStatus(@PathVariable Long id) {
        return Result.ok(departmentService.toggleStatus(id));
    }
}
