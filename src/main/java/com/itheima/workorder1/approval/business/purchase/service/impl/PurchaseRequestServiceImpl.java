package com.itheima.workorder1.approval.business.purchase.service.impl;

import com.itheima.workorder1.approval.business.purchase.dto.*;
import com.itheima.workorder1.approval.business.purchase.entity.PurchaseItem;
import com.itheima.workorder1.approval.business.purchase.entity.PurchaseRequest;
import com.itheima.workorder1.approval.business.purchase.repository.PurchaseItemRepository;
import com.itheima.workorder1.approval.business.purchase.repository.PurchaseRequestRepository;
import com.itheima.workorder1.approval.business.purchase.service.PurchaseRequestService;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import com.itheima.workorder1.approval.dto.SubmitApprovalDTO;
import com.itheima.workorder1.approval.entity.ApprovalInstance;
import com.itheima.workorder1.approval.repository.ApprovalInstanceRepository;
import com.itheima.workorder1.approval.service.ApprovalService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j @Service @RequiredArgsConstructor
public class PurchaseRequestServiceImpl implements PurchaseRequestService {

    private final PurchaseRequestRepository repository;
    private final PurchaseItemRepository itemRepository;
    private final ApprovalService approvalService;
    private final ApprovalInstanceRepository approvalInstanceRepository;
    private final UserRepository userRepository;

    @Override @Transactional
    public PurchaseRequestVO submit(PurchaseRequestDTO dto, Long applicantId) {
        String applicantName = userRepository.findById(applicantId).map(User::getUsername).orElse("未知");
        String title = applicantName + "的采购申请（¥" + dto.getTotalAmount() + "）";

        SubmitApprovalDTO approvalDTO = new SubmitApprovalDTO();
        approvalDTO.setTemplateId(dto.getTemplateId());
        approvalDTO.setTitle(title);
        approvalDTO.setFormData(String.format("{\"category\":\"%s\",\"totalAmount\":%.2f}", dto.getCategory(), dto.getTotalAmount()));
        ApprovalInstanceVO approval = approvalService.submit(approvalDTO, applicantId);

        PurchaseRequest entity = PurchaseRequest.builder()
                .approvalInstanceId(approval.getId()).applicantId(applicantId)
                .category(dto.getCategory()).totalAmount(dto.getTotalAmount())
                .description(dto.getDescription()).build();
        entity = repository.save(entity);
        final Long requestId = entity.getId();

        List<PurchaseItem> items = dto.getItems().stream().map(i -> PurchaseItem.builder()
                .requestId(requestId).itemName(i.getItemName())
                .specification(i.getSpecification()).quantity(i.getQuantity())
                .unitPrice(i.getUnitPrice()).build()).collect(Collectors.toList());
        itemRepository.saveAll(items);

        PurchaseRequestVO vo = PurchaseRequestVO.fromEntity(entity);
        vo.setApplicantName(applicantName);
        vo.setItems(items.stream().map(PurchaseItemVO::fromEntity).collect(Collectors.toList()));
        vo.setApproval(approval);
        return vo;
    }

    @Override
    public PageResult<PurchaseRequestVO> findMyPurchases(Long applicantId, Pageable pageable) {
        Page<PurchaseRequest> page = repository.findByApplicantIdOrderByCreatedAtDesc(applicantId, pageable);
        return toVOPage(page);
    }

    @Override
    public PageResult<PurchaseRequestVO> findAllPurchases(Pageable pageable, String keyword, String status) {
        Specification<PurchaseRequest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.isNotBlank(status)) {
                List<Long> statusIds = approvalInstanceRepository.findIdsByStatus(status);
                if (!statusIds.isEmpty()) predicates.add(root.get("approvalInstanceId").in(statusIds));
                else return cb.disjunction();
            }
            if (StringUtils.isNotBlank(keyword)) {
                String pattern = "%" + keyword + "%";
                Predicate descLike = cb.like(root.get("description"), pattern);
                List<Long> matchedUserIds = userRepository.findByUsernameContaining(keyword).stream()
                        .map(User::getId).collect(Collectors.toList());
                if (!matchedUserIds.isEmpty()) {
                    predicates.add(cb.or(descLike, root.get("applicantId").in(matchedUserIds)));
                } else {
                    predicates.add(descLike);
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<PurchaseRequest> page = repository.findAll(spec, pageable);
        return toVOPage(page);
    }

    @Override
    public PurchaseRequestVO findById(Long id, Long currentUserId) {
        PurchaseRequest entity = repository.findById(id).orElseThrow(() -> new RuntimeException("采购申请不存在"));
        PurchaseRequestVO vo = PurchaseRequestVO.fromEntity(entity);
        List<PurchaseItem> items = itemRepository.findByRequestIdOrderByCreatedAtAsc(id);
        vo.setItems(items.stream().map(PurchaseItemVO::fromEntity).collect(Collectors.toList()));
        userRepository.findById(entity.getApplicantId()).ifPresent(u -> { vo.setApplicantName(u.getUsername()); vo.setApplicantDepartment(u.getDepartment()); });
        vo.setApproval(approvalService.findById(entity.getApprovalInstanceId(), currentUserId));
        return vo;
    }

    private PageResult<PurchaseRequestVO> toVOPage(Page<PurchaseRequest> page) {
        Set<Long> userIds = page.getContent().stream().map(PurchaseRequest::getApplicantId).collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        Set<Long> approvalIds = page.getContent().stream().map(PurchaseRequest::getApprovalInstanceId).collect(Collectors.toSet());
        Map<Long, String> statuses = approvalInstanceRepository.findAllById(approvalIds).stream()
                .collect(Collectors.toMap(ApprovalInstance::getId, ApprovalInstance::getStatus, (a, b) -> a));
        return PageResult.of(page.map(r -> {
            PurchaseRequestVO vo = PurchaseRequestVO.fromEntity(r);
            vo.setApplicantName(userNames.getOrDefault(r.getApplicantId(), "未知"));
            vo.setStatus(statuses.getOrDefault(r.getApprovalInstanceId(), "DRAFT"));
            return vo;
        }));
    }
}
