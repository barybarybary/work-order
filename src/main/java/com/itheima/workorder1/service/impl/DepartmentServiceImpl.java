package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.dto.DepartmentDTO;
import com.itheima.workorder1.dto.DepartmentVO;
import com.itheima.workorder1.entity.Department;
import com.itheima.workorder1.repository.DepartmentRepository;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 部门 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;

    @Override
    public List<DepartmentVO> getTree() {
        List<Department> all = departmentRepository.findByStatusOrderBySortOrderAsc("ENABLED");
        Map<Long, List<Department>> childrenMap = all.stream()
                .filter(d -> d.getParentId() != null)
                .collect(Collectors.groupingBy(Department::getParentId));

        // 统计各部门人数（User.department 存的是部门名称字符串，需转为部门 ID）
        Map<String, Long> deptNameToId = all.stream()
                .collect(Collectors.toMap(Department::getName, Department::getId, (a, b) -> a));
        Map<Long, Long> memberCounts = userRepository.findAll().stream()
                .filter(u -> u.getDepartment() != null)
                .collect(Collectors.groupingBy(
                        u -> deptNameToId.getOrDefault(u.getDepartment(), 0L),
                        Collectors.counting()));

        return all.stream()
                .filter(d -> d.getParentId() == null)
                .map(d -> buildTree(d, childrenMap, memberCounts))
                .collect(Collectors.toList());
    }

    private DepartmentVO buildTree(Department d, Map<Long, List<Department>> childrenMap, Map<Long, Long> memberCounts) {
        DepartmentVO vo = DepartmentVO.fromEntity(d);
        vo.setMemberCount(memberCounts.getOrDefault(d.getId(), 0L));

        List<Department> children = childrenMap.getOrDefault(d.getId(), Collections.emptyList());
        if (!children.isEmpty()) {
            vo.setChildren(children.stream()
                    .map(child -> buildTree(child, childrenMap, memberCounts))
                    .collect(Collectors.toList()));
        }
        return vo;
    }

    @Override
    public List<DepartmentVO> getAllEnabled() {
        return departmentRepository.findByStatusOrderBySortOrderAsc("ENABLED")
                .stream().map(DepartmentVO::fromEntity).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DepartmentVO create(DepartmentDTO dto) {
        Department dept = departmentRepository.save(Department.builder()
                .name(dto.getName())
                .parentId(dto.getParentId())
                .description(dto.getDescription())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .build());
        log.info("部门创建: {}", dept.getName());
        return DepartmentVO.fromEntity(dept);
    }

    @Override
    @Transactional
    public DepartmentVO update(Long id, DepartmentDTO dto) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("部门不存在"));
        dept.setName(dto.getName());
        dept.setParentId(dto.getParentId());
        dept.setDescription(dto.getDescription());
        if (dto.getSortOrder() != null) dept.setSortOrder(dto.getSortOrder());
        dept = departmentRepository.save(dept);
        log.info("部门更新: {}", dept.getName());
        return DepartmentVO.fromEntity(dept);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("部门不存在"));

        // 检查是否有子部门
        List<Department> children = departmentRepository.findByParentIdOrderBySortOrderAsc(id);
        if (!children.isEmpty()) {
            throw new RuntimeException("该部门下还有子部门，请先删除子部门");
        }

        // 检查是否有人属于该部门（User.department 存的是部门名称字符串）
        long memberCount = userRepository.findAll().stream()
                .filter(u -> dept.getName().equals(u.getDepartment())).count();
        if (memberCount > 0) {
            throw new RuntimeException("该部门下还有 " + memberCount + " 名员工，请先转移员工");
        }

        departmentRepository.delete(dept);
        log.info("部门删除: {}", dept.getName());
    }

    @Override
    @Transactional
    public DepartmentVO toggleStatus(Long id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("部门不存在"));
        dept.setStatus("ENABLED".equals(dept.getStatus()) ? "DISABLED" : "ENABLED");
        dept = departmentRepository.save(dept);
        log.info("部门状态切换: id={}, status={}", id, dept.getStatus());
        return DepartmentVO.fromEntity(dept);
    }
}
