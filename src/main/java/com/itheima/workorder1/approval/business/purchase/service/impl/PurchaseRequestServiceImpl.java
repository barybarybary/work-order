package com.itheima.workorder1.approval.business.purchase.service.impl;

import com.itheima.workorder1.approval.business.purchase.dto.*;
import com.itheima.workorder1.approval.business.purchase.entity.PurchaseItem;
import com.itheima.workorder1.approval.business.purchase.entity.PurchaseRequest;
import com.itheima.workorder1.approval.business.purchase.repository.PurchaseItemRepository;
import com.itheima.workorder1.approval.business.purchase.repository.PurchaseRequestRepository;
import com.itheima.workorder1.approval.business.purchase.service.PurchaseRequestService;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import com.itheima.workorder1.approval.dto.SubmitApprovalDTO;
import com.itheima.workorder1.approval.service.ApprovalService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j @Service @RequiredArgsConstructor
public class PurchaseRequestServiceImpl implements PurchaseRequestService {

    private final PurchaseRequestRepository repository;
    private final PurchaseItemRepository itemRepository;
    private final ApprovalService approvalService;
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
        Map<Long, String> names = userRepository.findAllById(
                page.map(PurchaseRequest::getApplicantId).toSet()).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        return PageResult.of(page.map(r -> { PurchaseRequestVO vo = PurchaseRequestVO.fromEntity(r); vo.setApplicantName(names.get(r.getApplicantId())); return vo; }));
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
}
