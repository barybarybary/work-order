package com.itheima.workorder1.approval.business.leave.service.impl;

import com.itheima.workorder1.approval.business.leave.dto.LeaveRequestDTO;
import com.itheima.workorder1.approval.business.leave.dto.LeaveRequestVO;
import com.itheima.workorder1.approval.business.leave.entity.LeaveRequest;
import com.itheima.workorder1.approval.business.leave.repository.LeaveRequestRepository;
import com.itheima.workorder1.approval.business.leave.service.LeaveRequestService;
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
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeaveRequestServiceImpl implements LeaveRequestService {

    private final LeaveRequestRepository leaveRepository;
    private final ApprovalService approvalService;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public LeaveRequestVO submit(LeaveRequestDTO dto, Long applicantId) {
        // 1. 构建审批标题
        String applicantName = userRepository.findById(applicantId)
                .map(User::getUsername).orElse("未知");
        String title = applicantName + "的" + getLeaveTypeName(dto.getLeaveType())
                + "(" + dto.getStartDate() + " 至 " + dto.getEndDate() + "，共" + dto.getDays() + "天)";

        // 2. 构建表单数据 JSON
        String formData = String.format(
                "{\"leaveType\":\"%s\",\"startDate\":\"%s\",\"endDate\":\"%s\",\"days\":%.1f,\"reason\":\"%s\"}",
                dto.getLeaveType(), dto.getStartDate(), dto.getEndDate(),
                dto.getDays(), dto.getReason() != null ? dto.getReason() : "");

        // 3. 提交审批（复用审批引擎）
        SubmitApprovalDTO approvalDTO = new SubmitApprovalDTO();
        approvalDTO.setTemplateId(dto.getTemplateId());
        approvalDTO.setTitle(title);
        approvalDTO.setFormData(formData);
        ApprovalInstanceVO approval = approvalService.submit(approvalDTO, applicantId);

        // 4. 创建请假记录（关联审批实例）
        LeaveRequest leave = LeaveRequest.builder()
                .approvalInstanceId(approval.getId())
                .applicantId(applicantId)
                .leaveType(dto.getLeaveType())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .days(dto.getDays())
                .reason(dto.getReason())
                .build();
        leave = leaveRepository.save(leave);

        // 5. 组装返回
        LeaveRequestVO vo = LeaveRequestVO.fromEntity(leave);
        vo.setApplicantName(applicantName);
        vo.setApproval(approval);
        return vo;
    }

    @Override
    public PageResult<LeaveRequestVO> findMyLeaves(Long applicantId, Pageable pageable) {
        Page<LeaveRequest> page = leaveRepository.findByApplicantIdOrderByCreatedAtDesc(applicantId, pageable);

        Set<Long> userIds = page.getContent().stream()
                .map(LeaveRequest::getApplicantId).collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));

        var vos = page.getContent().stream().map(r -> {
            LeaveRequestVO vo = LeaveRequestVO.fromEntity(r);
            vo.setApplicantName(userNames.getOrDefault(r.getApplicantId(), "未知"));
            return vo;
        }).collect(Collectors.toList());

        return PageResult.of(page.map(r -> {
            LeaveRequestVO vo = LeaveRequestVO.fromEntity(r);
            vo.setApplicantName(userNames.get(r.getApplicantId()));
            return vo;
        }));
    }

    @Override
    public LeaveRequestVO findById(Long id, Long currentUserId) {
        LeaveRequest leave = leaveRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("请假申请不存在"));

        LeaveRequestVO vo = LeaveRequestVO.fromEntity(leave);

        // 填充申请人信息
        userRepository.findById(leave.getApplicantId()).ifPresent(u -> {
            vo.setApplicantName(u.getUsername());
            vo.setApplicantDepartment(u.getDepartment());
        });

        // 填充审批进度（复用审批引擎）
        ApprovalInstanceVO approval = approvalService.findById(leave.getApprovalInstanceId(), currentUserId);
        vo.setApproval(approval);

        return vo;
    }

    private String getLeaveTypeName(String type) {
        switch (type) {
            case "SICK": return "病假";
            case "PERSONAL": return "事假";
            case "ANNUAL": return "年假";
            case "MARRIAGE": return "婚假";
            case "MATERNITY": return "产假";
            default: return "请假";
        }
    }
}
