package com.itheima.workorder1.approval.business.travel.service.impl;

import com.itheima.workorder1.approval.business.travel.dto.TravelRequestDTO;
import com.itheima.workorder1.approval.business.travel.dto.TravelRequestVO;
import com.itheima.workorder1.approval.business.travel.entity.TravelRequest;
import com.itheima.workorder1.approval.business.travel.repository.TravelRequestRepository;
import com.itheima.workorder1.approval.business.travel.service.TravelRequestService;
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
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j @Service @RequiredArgsConstructor
public class TravelRequestServiceImpl implements TravelRequestService {

    private final TravelRequestRepository repository;
    private final ApprovalService approvalService;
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
        Map<Long, String> names = userRepository.findAllById(
                page.map(TravelRequest::getApplicantId).toSet()).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        return PageResult.of(page.map(r -> { TravelRequestVO vo = TravelRequestVO.fromEntity(r); vo.setApplicantName(names.get(r.getApplicantId())); return vo; }));
    }

    @Override
    public TravelRequestVO findById(Long id, Long currentUserId) {
        TravelRequest entity = repository.findById(id).orElseThrow(() -> new RuntimeException("出差申请不存在"));
        TravelRequestVO vo = TravelRequestVO.fromEntity(entity);
        userRepository.findById(entity.getApplicantId()).ifPresent(u -> { vo.setApplicantName(u.getUsername()); vo.setApplicantDepartment(u.getDepartment()); });
        vo.setApproval(approvalService.findById(entity.getApprovalInstanceId(), currentUserId));
        return vo;
    }
}
