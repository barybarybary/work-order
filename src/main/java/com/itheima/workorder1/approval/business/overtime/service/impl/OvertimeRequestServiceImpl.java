package com.itheima.workorder1.approval.business.overtime.service.impl;

import com.itheima.workorder1.approval.business.overtime.dto.OvertimeRequestDTO;
import com.itheima.workorder1.approval.business.overtime.dto.OvertimeRequestVO;
import com.itheima.workorder1.approval.business.overtime.entity.OvertimeRequest;
import com.itheima.workorder1.approval.business.overtime.repository.OvertimeRequestRepository;
import com.itheima.workorder1.approval.business.overtime.service.OvertimeRequestService;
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
public class OvertimeRequestServiceImpl implements OvertimeRequestService {

    private final OvertimeRequestRepository repository;
    private final ApprovalService approvalService;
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
        Map<Long, String> names = userRepository.findAllById(
                page.map(OvertimeRequest::getApplicantId).toSet()).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        return PageResult.of(page.map(r -> { OvertimeRequestVO vo = OvertimeRequestVO.fromEntity(r); vo.setApplicantName(names.get(r.getApplicantId())); return vo; }));
    }

    @Override
    public OvertimeRequestVO findById(Long id, Long currentUserId) {
        OvertimeRequest entity = repository.findById(id).orElseThrow(() -> new RuntimeException("加班申请不存在"));
        OvertimeRequestVO vo = OvertimeRequestVO.fromEntity(entity);
        userRepository.findById(entity.getApplicantId()).ifPresent(u -> { vo.setApplicantName(u.getUsername()); vo.setApplicantDepartment(u.getDepartment()); });
        vo.setApproval(approvalService.findById(entity.getApprovalInstanceId(), currentUserId));
        return vo;
    }
}
