package com.itheima.workorder1.approval.business.seal.service.impl;

import com.itheima.workorder1.approval.business.seal.dto.SealRequestDTO;
import com.itheima.workorder1.approval.business.seal.dto.SealRequestVO;
import com.itheima.workorder1.approval.business.seal.entity.SealRequest;
import com.itheima.workorder1.approval.business.seal.repository.SealRequestRepository;
import com.itheima.workorder1.approval.business.seal.service.SealRequestService;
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
public class SealRequestServiceImpl implements SealRequestService {

    private final SealRequestRepository repository;
    private final ApprovalService approvalService;
    private final ApprovalInstanceRepository approvalInstanceRepository;
    private final UserRepository userRepository;

    private String getSealTypeName(String type) {
        switch (type) { case "OFFICIAL": return "公章"; case "CONTRACT": return "合同章"; case "FINANCE": return "财务章"; case "LEGAL": return "法人章"; default: return "印章"; }
    }

    @Override @Transactional
    public SealRequestVO submit(SealRequestDTO dto, Long applicantId) {
        String applicantName = userRepository.findById(applicantId).map(User::getUsername).orElse("未知");
        String title = applicantName + "的用章申请（" + getSealTypeName(dto.getSealType()) + "，" + dto.getCopies() + "份）";

        SubmitApprovalDTO approvalDTO = new SubmitApprovalDTO();
        approvalDTO.setTemplateId(dto.getTemplateId());
        approvalDTO.setTitle(title);
        approvalDTO.setFormData(String.format("{\"sealType\":\"%s\",\"purpose\":\"%s\",\"copies\":%d}", dto.getSealType(), dto.getPurpose(), dto.getCopies()));
        ApprovalInstanceVO approval = approvalService.submit(approvalDTO, applicantId);

        SealRequest entity = SealRequest.builder()
                .approvalInstanceId(approval.getId()).applicantId(applicantId)
                .sealType(dto.getSealType()).purpose(dto.getPurpose())
                .fileName(dto.getFileName()).copies(dto.getCopies() != null ? dto.getCopies() : 1)
                .remark(dto.getRemark()).build();
        entity = repository.save(entity);

        SealRequestVO vo = SealRequestVO.fromEntity(entity);
        vo.setApplicantName(applicantName);
        vo.setApproval(approval);
        return vo;
    }

    @Override
    public PageResult<SealRequestVO> findMySeals(Long applicantId, Pageable pageable) {
        Page<SealRequest> page = repository.findByApplicantIdOrderByCreatedAtDesc(applicantId, pageable);
        return toVOPage(page);
    }

    @Override
    public PageResult<SealRequestVO> findAllSeals(Pageable pageable, String keyword, String status) {
        Specification<SealRequest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.isNotBlank(status)) {
                List<Long> statusIds = approvalInstanceRepository.findIdsByStatus(status);
                if (!statusIds.isEmpty()) predicates.add(root.get("approvalInstanceId").in(statusIds));
                else return cb.disjunction();
            }
            if (StringUtils.isNotBlank(keyword)) {
                String pattern = "%" + keyword + "%";
                Predicate remarkLike = cb.like(root.get("remark"), pattern);
                List<Long> matchedUserIds = userRepository.findByUsernameContaining(keyword).stream()
                        .map(User::getId).collect(Collectors.toList());
                if (!matchedUserIds.isEmpty()) {
                    predicates.add(cb.or(remarkLike, root.get("applicantId").in(matchedUserIds)));
                } else {
                    predicates.add(remarkLike);
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<SealRequest> page = repository.findAll(spec, pageable);
        return toVOPage(page);
    }

    @Override
    public SealRequestVO findById(Long id, Long currentUserId) {
        SealRequest entity = repository.findById(id).orElseThrow(() -> new RuntimeException("用章申请不存在"));
        SealRequestVO vo = SealRequestVO.fromEntity(entity);
        userRepository.findById(entity.getApplicantId()).ifPresent(u -> { vo.setApplicantName(u.getUsername()); vo.setApplicantDepartment(u.getDepartment()); });
        vo.setApproval(approvalService.findById(entity.getApprovalInstanceId(), currentUserId));
        return vo;
    }

    private PageResult<SealRequestVO> toVOPage(Page<SealRequest> page) {
        Set<Long> userIds = page.getContent().stream().map(SealRequest::getApplicantId).collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        Set<Long> approvalIds = page.getContent().stream().map(SealRequest::getApprovalInstanceId).collect(Collectors.toSet());
        Map<Long, String> statuses = approvalInstanceRepository.findAllById(approvalIds).stream()
                .collect(Collectors.toMap(ApprovalInstance::getId, ApprovalInstance::getStatus, (a, b) -> a));
        return PageResult.of(page.map(r -> {
            SealRequestVO vo = SealRequestVO.fromEntity(r);
            vo.setApplicantName(userNames.getOrDefault(r.getApplicantId(), "未知"));
            vo.setStatus(statuses.getOrDefault(r.getApprovalInstanceId(), "DRAFT"));
            return vo;
        }));
    }
}
