package com.itheima.workorder1.approval.business.overtime.service.impl;

import com.itheima.workorder1.approval.business.overtime.dto.OvertimeRequestDTO;
import com.itheima.workorder1.approval.business.overtime.dto.OvertimeRequestVO;
import com.itheima.workorder1.approval.business.overtime.entity.OvertimeRequest;
import com.itheima.workorder1.approval.business.overtime.repository.OvertimeRequestRepository;
import com.itheima.workorder1.approval.business.overtime.service.OvertimeRequestService;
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
public class OvertimeRequestServiceImpl implements OvertimeRequestService {

    private final OvertimeRequestRepository repository;
    private final ApprovalService approvalService;
    private final ApprovalInstanceRepository approvalInstanceRepository;
    private final UserRepository userRepository;

    @Override @Transactional
    public OvertimeRequestVO submit(OvertimeRequestDTO dto, Long applicantId) {
        String applicantName = userRepository.findById(applicantId).map(User::getUsername).orElse("未知");
        String title = applicantName + "的加班申请（" + dto.getOvertimeDate() + "，" + dto.getStartTime() + "-" + dto.getEndTime() + "，共" + dto.getHours() + "小时）";

        SubmitApprovalDTO approvalDTO = new SubmitApprovalDTO();
        approvalDTO.setTemplateId(dto.getTemplateId());
        approvalDTO.setTitle(title);
        approvalDTO.setFormData(String.format("{\"overtimeDate\":\"%s\",\"hours\":%.1f}", dto.getOvertimeDate(), dto.getHours()));
        ApprovalInstanceVO approval = approvalService.submit(approvalDTO, applicantId);

        OvertimeRequest entity = OvertimeRequest.builder()
                .approvalInstanceId(approval.getId()).applicantId(applicantId)
                .overtimeDate(dto.getOvertimeDate()).startTime(dto.getStartTime())
                .endTime(dto.getEndTime()).hours(dto.getHours()).reason(dto.getReason()).build();
        entity = repository.save(entity);

        OvertimeRequestVO vo = OvertimeRequestVO.fromEntity(entity);
        vo.setApplicantName(applicantName);
        vo.setApproval(approval);
        return vo;
    }

    @Override
    public PageResult<OvertimeRequestVO> findMyOvertimes(Long applicantId, Pageable pageable) {
        Page<OvertimeRequest> page = repository.findByApplicantIdOrderByCreatedAtDesc(applicantId, pageable);
        return toVOPage(page);
    }

    @Override
    public PageResult<OvertimeRequestVO> findAllOvertimes(Pageable pageable, String keyword, String status) {
        Specification<OvertimeRequest> spec = (root, query, cb) -> {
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
        Page<OvertimeRequest> page = repository.findAll(spec, pageable);
        return toVOPage(page);
    }

    @Override
    public OvertimeRequestVO findById(Long id, Long currentUserId) {
        OvertimeRequest entity = repository.findById(id).orElseThrow(() -> new RuntimeException("加班申请不存在"));
        OvertimeRequestVO vo = OvertimeRequestVO.fromEntity(entity);
        userRepository.findById(entity.getApplicantId()).ifPresent(u -> { vo.setApplicantName(u.getUsername()); vo.setApplicantDepartment(u.getDepartment()); });
        vo.setApproval(approvalService.findById(entity.getApprovalInstanceId(), currentUserId));
        return vo;
    }

    private PageResult<OvertimeRequestVO> toVOPage(Page<OvertimeRequest> page) {
        Set<Long> userIds = page.getContent().stream().map(OvertimeRequest::getApplicantId).collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        Set<Long> approvalIds = page.getContent().stream().map(OvertimeRequest::getApprovalInstanceId).collect(Collectors.toSet());
        Map<Long, String> statuses = approvalInstanceRepository.findAllById(approvalIds).stream()
                .collect(Collectors.toMap(ApprovalInstance::getId, ApprovalInstance::getStatus, (a, b) -> a));
        return PageResult.of(page.map(r -> {
            OvertimeRequestVO vo = OvertimeRequestVO.fromEntity(r);
            vo.setApplicantName(userNames.getOrDefault(r.getApplicantId(), "未知"));
            vo.setStatus(statuses.getOrDefault(r.getApprovalInstanceId(), "DRAFT"));
            return vo;
        }));
    }
}
