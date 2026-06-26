package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.dto.WorkOrderTypeDTO;
import com.itheima.workorder1.dto.WorkOrderTypeVO;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.entity.WorkOrderType;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.repository.WorkOrderTypeRepository;
import com.itheima.workorder1.service.WorkOrderTypeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 工单类型 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderTypeServiceImpl implements WorkOrderTypeService {

    private final WorkOrderTypeRepository typeRepository;
    private final UserRepository userRepository;

    @Override
    public List<WorkOrderTypeVO> findAll() {
        return typeRepository.findAllByOrderBySortOrderAsc().stream()
                .map(WorkOrderTypeVO::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<WorkOrderTypeVO> findEnabled() {
        return typeRepository.findByStatusOrderBySortOrderAsc("ENABLED").stream()
                .map(WorkOrderTypeVO::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<WorkOrderTypeVO> findByUserDept(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        String dept = user.getDepartment();

        return typeRepository.findByStatusOrderBySortOrderAsc("ENABLED").stream()
                .filter(t -> {
                    // visibleDept 为空或 ALL 表示全部可见
                    if (t.getVisibleDept() == null || t.getVisibleDept().isBlank()
                            || "ALL".equalsIgnoreCase(t.getVisibleDept())) {
                        return true;
                    }
                    // 逗号分隔匹配
                    return Arrays.stream(t.getVisibleDept().split(","))
                            .map(String::trim)
                            .anyMatch(d -> d.equals(dept));
                })
                .map(WorkOrderTypeVO::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public WorkOrderTypeVO create(WorkOrderTypeDTO dto) {
        WorkOrderType type = WorkOrderType.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .visibleDept(dto.getVisibleDept())
                .engineerDept(dto.getEngineerDept())
                .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0)
                .status("ENABLED")
                .build();
        type = typeRepository.save(type);
        log.info("工单类型创建: name={}, engineerDept={}", type.getName(), type.getEngineerDept());
        return WorkOrderTypeVO.fromEntity(type);
    }

    @Override
    @Transactional
    public WorkOrderTypeVO update(Long id, WorkOrderTypeDTO dto) {
        WorkOrderType type = typeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("工单类型不存在: id=" + id));

        if (dto.getName() != null) type.setName(dto.getName());
        if (dto.getDescription() != null) type.setDescription(dto.getDescription());
        if (dto.getVisibleDept() != null) type.setVisibleDept(dto.getVisibleDept());
        if (dto.getEngineerDept() != null) type.setEngineerDept(dto.getEngineerDept());
        if (dto.getSortOrder() != null) type.setSortOrder(dto.getSortOrder());

        type = typeRepository.save(type);
        log.info("工单类型更新: id={}", id);
        return WorkOrderTypeVO.fromEntity(type);
    }

    @Override
    @Transactional
    public WorkOrderTypeVO toggleStatus(Long id) {
        WorkOrderType type = typeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("工单类型不存在: id=" + id));
        type.setStatus("ENABLED".equals(type.getStatus()) ? "DISABLED" : "ENABLED");
        type = typeRepository.save(type);
        log.info("工单类型状态切换: id={}, status={}", id, type.getStatus());
        return WorkOrderTypeVO.fromEntity(type);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!typeRepository.existsById(id)) {
            throw new RuntimeException("工单类型不存在: id=" + id);
        }
        typeRepository.deleteById(id);
        log.info("工单类型删除: id={}", id);
    }
}
