package com.itheima.workorder1.approval.service.impl;

import com.itheima.workorder1.approval.dto.*;
import com.itheima.workorder1.approval.entity.*;
import com.itheima.workorder1.approval.repository.*;
import com.itheima.workorder1.approval.service.ApprovalAdminService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.service.OperationLogService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 审批管理服务实现（管理端）
 * 负责审批模板和节点的 CRUD
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalAdminServiceImpl implements ApprovalAdminService {

    private final ApprovalTemplateRepository templateRepository;
    private final ApprovalNodeRepository nodeRepository;
    private final UserRepository userRepository;
    private final OperationLogService operationLogService;

    // ==================== 模板管理 ====================

    @Override
    public PageResult<ApprovalTemplateVO> listTemplates(Pageable pageable, String category, String status) {
        Specification<ApprovalTemplate> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (category != null && !category.isEmpty()) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ApprovalTemplate> page = templateRepository.findAll(spec, pageable);
        List<ApprovalTemplateVO> vos = page.getContent().stream()
                .map(ApprovalTemplateVO::fromEntity)
                .collect(Collectors.toList());

        return PageResult.of(page.map(t -> ApprovalTemplateVO.fromEntity(t)));
    }

    @Override
    public ApprovalTemplateVO getTemplateDetail(Long templateId) {
        ApprovalTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new RuntimeException("审批模板不存在"));

        ApprovalTemplateVO vo = ApprovalTemplateVO.fromEntity(template);

        // 加载节点列表
        List<ApprovalNode> nodes = nodeRepository
                .findByTemplateIdAndIsDeletedFalseOrderBySequenceOrderAsc(templateId);
        vo.setNodes(nodes.stream().map(ApprovalNodeVO::fromEntity).collect(Collectors.toList()));

        return vo;
    }

    @Override
    @Transactional
    public ApprovalTemplateVO createTemplate(ApprovalTemplateDTO dto) {
        ApprovalTemplate template = ApprovalTemplate.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .category(dto.getCategory())
                .status(dto.getStatus() != null ? dto.getStatus() : "ENABLED")
                .formSchema(dto.getFormSchema())
                .build();
        template = templateRepository.save(template);

        operationLogService.log(1L, "系统", "CREATE_TEMPLATE",
                "APPROVAL", template.getId(), "创建审批模板: " + template.getName());

        return ApprovalTemplateVO.fromEntity(template);
    }

    @Override
    @Transactional
    public ApprovalTemplateVO updateTemplate(Long templateId, ApprovalTemplateDTO dto) {
        ApprovalTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new RuntimeException("审批模板不存在"));

        template.setName(dto.getName());
        template.setDescription(dto.getDescription());
        template.setCategory(dto.getCategory());
        if (dto.getStatus() != null) {
            template.setStatus(dto.getStatus());
        }
        template.setFormSchema(dto.getFormSchema());
        template = templateRepository.save(template);

        operationLogService.log(1L, "系统", "UPDATE_TEMPLATE",
                "APPROVAL", template.getId(), "更新审批模板: " + template.getName());

        return ApprovalTemplateVO.fromEntity(template);
    }

    @Override
    @Transactional
    public void deleteTemplate(Long templateId) {
        if (!templateRepository.existsById(templateId)) {
            throw new RuntimeException("审批模板不存在");
        }

        // 级联软删除节点
        nodeRepository.softDeleteByTemplateId(templateId);

        templateRepository.deleteById(templateId);

        operationLogService.log(1L, "系统", "DELETE_TEMPLATE",
                "APPROVAL", templateId, "删除审批模板: id=" + templateId);
    }

    // ==================== 节点管理 ====================

    @Override
    public List<ApprovalNodeVO> listNodes(Long templateId) {
        if (!templateRepository.existsById(templateId)) {
            throw new RuntimeException("审批模板不存在");
        }

        List<ApprovalNode> nodes = nodeRepository
                .findByTemplateIdAndIsDeletedFalseOrderBySequenceOrderAsc(templateId);

        return nodes.stream().map(ApprovalNodeVO::fromEntity).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ApprovalNodeVO createNode(Long templateId, ApprovalNodeDTO dto) {
        if (!templateRepository.existsById(templateId)) {
            throw new RuntimeException("审批模板不存在");
        }

        ApprovalNode node = ApprovalNode.builder()
                .templateId(templateId)
                .nodeName(dto.getNodeName())
                .sequenceOrder(dto.getSequenceOrder())
                .approverType(dto.getApproverType())
                .approverValue(dto.getApproverValue())
                .signType(dto.getSignType() != null ? dto.getSignType() : "OR_SIGN")
                .conditionExpression(dto.getConditionExpression())
                .build();
        node = nodeRepository.save(node);

        operationLogService.log(1L, "系统", "CREATE_NODE",
                "APPROVAL", node.getId(), "创建审批节点: " + node.getNodeName()
                        + " (模板ID=" + templateId + ")");

        return ApprovalNodeVO.fromEntity(node);
    }

    @Override
    @Transactional
    public ApprovalNodeVO updateNode(Long templateId, Long nodeId, ApprovalNodeDTO dto) {
        ApprovalNode node = nodeRepository.findById(nodeId)
                .orElseThrow(() -> new RuntimeException("审批节点不存在"));

        if (!node.getTemplateId().equals(templateId)) {
            throw new RuntimeException("节点不属于该模板");
        }

        node.setNodeName(dto.getNodeName());
        node.setSequenceOrder(dto.getSequenceOrder());
        node.setApproverType(dto.getApproverType());
        node.setApproverValue(dto.getApproverValue());
        node.setSignType(dto.getSignType());
        node.setConditionExpression(dto.getConditionExpression());
        node = nodeRepository.save(node);

        operationLogService.log(1L, "系统", "UPDATE_NODE",
                "APPROVAL", node.getId(), "更新审批节点: " + node.getNodeName());

        return ApprovalNodeVO.fromEntity(node);
    }

    @Override
    @Transactional
    public void deleteNode(Long templateId, Long nodeId) {
        ApprovalNode node = nodeRepository.findById(nodeId)
                .orElseThrow(() -> new RuntimeException("审批节点不存在"));

        if (!node.getTemplateId().equals(templateId)) {
            throw new RuntimeException("节点不属于该模板");
        }

        // 软删除
        node.setIsDeleted(true);
        nodeRepository.save(node);

        operationLogService.log(1L, "系统", "DELETE_NODE",
                "APPROVAL", node.getId(), "删除审批节点: " + node.getNodeName()
                        + " (模板ID=" + templateId + ")");
    }
}
