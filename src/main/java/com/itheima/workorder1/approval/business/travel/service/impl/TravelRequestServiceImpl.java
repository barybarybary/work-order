package com.itheima.workorder1.approval.business.travel.service.impl;

import com.itheima.workorder1.approval.business.travel.dto.TravelRequestDTO;
import com.itheima.workorder1.approval.business.travel.dto.TravelRequestVO;
import com.itheima.workorder1.approval.business.travel.entity.TravelRequest;
import com.itheima.workorder1.approval.business.travel.repository.TravelRequestRepository;
import com.itheima.workorder1.approval.business.travel.service.TravelRequestService;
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
public class TravelRequestServiceImpl implements TravelRequestService {

    private final TravelRequestRepository repository;
    private final ApprovalService approvalService;
    private final ApprovalInstanceRepository approvalInstanceRepository;
    private final UserRepository userRepository;

    @Override @Transactional
    public TravelRequestVO submit(TravelRequestDTO dto, Long applicantId) {
        String applicantName = userRepository.findById(applicantId).map(User::getUsername).orElse("未知");
        String title = applicantName + "的出差申请（" + dto.getDestination() + "，" + dto.getDays() + "天）";
        String formData = String.format("{\"destination\":\"%s\",\"days\":%.1f,\"budget\":%s}",
                dto.getDestination(), dto.getDays(),
                dto.getBudget() != null ? dto.getBudget().toString() : "0");

        SubmitApprovalDTO approvalDTO = new SubmitApprovalDTO();
        approvalDTO.setTemplateId(dto.getTemplateId());
        approvalDTO.setTitle(title);
        approvalDTO.setFormData(formData);
        ApprovalInstanceVO approval = approvalService.submit(approvalDTO, applicantId);

        TravelRequest entity = TravelRequest.builder()
                .approvalInstanceId(approval.getId()).applicantId(applicantId)
                .destination(dto.getDestination()).startDate(dto.getStartDate())
                .endDate(dto.getEndDate()).days(dto.getDays())
                .budget(dto.getBudget()).reason(dto.getReason()).build();
        entity = repository.save(entity);

        TravelRequestVO vo = TravelRequestVO.fromEntity(entity);
        vo.setApplicantName(applicantName);
        vo.setApproval(approval);
        return vo;
    }

    @Override
    public PageResult<TravelRequestVO> findMyTravels(Long applicantId, Pageable pageable) {
        Page<TravelRequest> page = repository.findByApplicantIdOrderByCreatedAtDesc(applicantId, pageable);
        return toVOPage(page);
    }

    @Override
    public PageResult<TravelRequestVO> findAllTravels(Pageable pageable, String keyword, String status) {
        Specification<TravelRequest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.isNotBlank(status)) {
                List<Long> statusIds = approvalInstanceRepository.findIdsByStatus(status);
                if (!statusIds.isEmpty()) predicates.add(root.get("approvalInstanceId").in(statusIds));
                else return cb.disjunction();
            }
            if (StringUtils.isNotBlank(keyword)) {
                String pattern = "%" + keyword + "%";
                Predicate reasonLike = cb.like(root.get("reason"), pattern);
                List<Long> matchedUserIds = userRepository.findByUsernameContaining(keyword).stream()
                        .map(User::getId).collect(Collectors.toList());
                if (!matchedUserIds.isEmpty()) {
                    predicates.add(cb.or(reasonLike, root.get("applicantId").in(matchedUserIds)));
                } else {
                    predicates.add(reasonLike);
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<TravelRequest> page = repository.findAll(spec, pageable);
        return toVOPage(page);
    }

    @Override
    public TravelRequestVO findById(Long id, Long currentUserId) {
        TravelRequest entity = repository.findById(id).orElseThrow(() -> new RuntimeException("出差申请不存在"));
        TravelRequestVO vo = TravelRequestVO.fromEntity(entity);
        userRepository.findById(entity.getApplicantId()).ifPresent(u -> { vo.setApplicantName(u.getUsername()); vo.setApplicantDepartment(u.getDepartment()); });
        vo.setApproval(approvalService.findById(entity.getApprovalInstanceId(), currentUserId));
        return vo;
    }

    private PageResult<TravelRequestVO> toVOPage(Page<TravelRequest> page) {
        Set<Long> userIds = page.getContent().stream().map(TravelRequest::getApplicantId).collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        Set<Long> approvalIds = page.getContent().stream().map(TravelRequest::getApprovalInstanceId).collect(Collectors.toSet());
        Map<Long, String> statuses = approvalInstanceRepository.findAllById(approvalIds).stream()
                .collect(Collectors.toMap(ApprovalInstance::getId, ApprovalInstance::getStatus, (a, b) -> a));
        return PageResult.of(page.map(r -> {
            TravelRequestVO vo = TravelRequestVO.fromEntity(r);
            vo.setApplicantName(userNames.getOrDefault(r.getApplicantId(), "未知"));
            vo.setStatus(statuses.getOrDefault(r.getApprovalInstanceId(), "DRAFT"));
            return vo;
        }));
    }
}
