package com.itheima.workorder1.approval.business.contract.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.workorder1.approval.business.contract.dto.ContractRequestDTO;
import com.itheima.workorder1.approval.business.contract.dto.ContractRequestVO;
import com.itheima.workorder1.approval.business.contract.entity.ContractRequest;
import com.itheima.workorder1.approval.business.contract.repository.ContractRequestRepository;
import com.itheima.workorder1.approval.business.contract.service.ContractRequestService;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import com.itheima.workorder1.approval.dto.SubmitApprovalDTO;
import com.itheima.workorder1.approval.service.ApprovalService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContractRequestServiceImpl implements ContractRequestService {

    private final ContractRequestRepository contractRepository;
    private final ApprovalService approvalService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional
    public ContractRequestVO submit(ContractRequestDTO dto, Long applicantId) {
        // 1. 构建审批标题
        String applicantName = userRepository.findById(applicantId)
                .map(User::getUsername).orElse("未知");
        String title = applicantName + "的" + getContractTypeName(dto.getContractType())
                + "（与" + dto.getPartyB() + "公司 金额¥" + dto.getContractAmount() + "）";

        // 2. 构建表单数据 JSON（用 Jackson 序列化，自动转义特殊字符）
        Map<String, Object> formMap = new HashMap<>();
        formMap.put("contractTitle", dto.getContractTitle());
        formMap.put("partyB", dto.getPartyB());
        formMap.put("contractAmount", dto.getContractAmount());
        formMap.put("contractType", dto.getContractType());
        formMap.put("startDate", dto.getStartDate() != null ? dto.getStartDate().toString() : "");
        formMap.put("endDate", dto.getEndDate() != null ? dto.getEndDate().toString() : "");
        formMap.put("paymentTerms", dto.getPaymentTerms() != null ? dto.getPaymentTerms() : "");
        formMap.put("keyClauses", dto.getKeyClauses() != null ? dto.getKeyClauses() : "");
        formMap.put("contractFile", dto.getContractFile() != null ? dto.getContractFile() : "");
        formMap.put("remark", dto.getRemark() != null ? dto.getRemark() : "");
        String formData;
        try {
            formData = objectMapper.writeValueAsString(formMap);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("表单数据序列化失败", e);
        }

        // 3. 提交审批（复用审批引擎）
        SubmitApprovalDTO approvalDTO = new SubmitApprovalDTO();
        approvalDTO.setTemplateId(dto.getTemplateId());
        approvalDTO.setTitle(title);
        approvalDTO.setFormData(formData);
        ApprovalInstanceVO approval = approvalService.submit(approvalDTO, applicantId);

        // 4. 创建合同记录（关联审批实例）
        ContractRequest contract = ContractRequest.builder()
                .approvalInstanceId(approval.getId())
                .applicantId(applicantId)
                .contractTitle(dto.getContractTitle())
                .partyB(dto.getPartyB())
                .contractAmount(dto.getContractAmount())
                .contractType(dto.getContractType())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .paymentTerms(dto.getPaymentTerms())
                .keyClauses(dto.getKeyClauses())
                .remark(dto.getRemark())
                .contractFile(dto.getContractFile())
                .build();
        contractRepository.save(contract);

        // 5. 组装返回
        ContractRequestVO vo = ContractRequestVO.fromEntity(contract);
        vo.setApplicantName(applicantName);
        vo.setApproval(approval);
        return vo;
    }

    @Override
    public PageResult<ContractRequestVO> findMyContracts(Long applicantId, Pageable pageable) {
        Page<ContractRequest> page = contractRepository.findByApplicantIdOrderByCreatedAtDesc(applicantId, pageable);

        Set<Long> userIds = page.getContent().stream()
                .map(ContractRequest::getApplicantId).collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));

        // 批量加载审批实例，填充 status
        Set<Long> instanceIds = page.getContent().stream()
                .map(ContractRequest::getApprovalInstanceId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Map<Long, String> statusMap = approvalService.findStatusByInstanceIds(instanceIds);

        return PageResult.of(page.map(r -> buildVO(r, userNames, statusMap)));
    }

    private ContractRequestVO buildVO(ContractRequest r, Map<Long, String> userNames, Map<Long, String> statusMap) {
        ContractRequestVO vo = ContractRequestVO.fromEntity(r);
        vo.setApplicantName(userNames.getOrDefault(r.getApplicantId(), "未知"));
        String s = statusMap.get(r.getApprovalInstanceId());
        if (s != null) {
            com.itheima.workorder1.approval.dto.ApprovalInstanceVO avo =
                    new com.itheima.workorder1.approval.dto.ApprovalInstanceVO();
            avo.setStatus(s);
            vo.setApproval(avo);
        }
        return vo;
    }

    @Override
    public PageResult<ContractRequestVO> findAll(Pageable pageable, String status) {
        Page<ContractRequest> page = contractRepository.findAll(pageable);
        Set<Long> userIds = page.getContent().stream()
                .map(ContractRequest::getApplicantId).collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        Set<Long> instanceIds = page.getContent().stream()
                .map(ContractRequest::getApprovalInstanceId).filter(id -> id != null).collect(Collectors.toSet());
        Map<Long, String> statusMap = approvalService.findStatusByInstanceIds(instanceIds);
        List<ContractRequestVO> vos = page.getContent().stream()
                .map(r -> buildVO(r, userNames, statusMap)).collect(Collectors.toList());
        return PageResult.of(new PageImpl<>(vos, pageable, page.getTotalElements()));
    }

    @Override
    public ContractRequestVO findById(Long id, Long currentUserId) {
        ContractRequest contract = contractRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("合同申请不存在"));

        ContractRequestVO vo = ContractRequestVO.fromEntity(contract);

        // 填充申请人信息
        userRepository.findById(contract.getApplicantId()).ifPresent(u -> {
            vo.setApplicantName(u.getUsername());
            vo.setApplicantDepartment(u.getDepartment());
        });

        // 填充审批进度（复用审批引擎）
        if (contract.getApprovalInstanceId() != null) {
            ApprovalInstanceVO approval = approvalService.findById(contract.getApprovalInstanceId(), currentUserId);
            vo.setApproval(approval);
        }

        return vo;
    }

    private String getContractTypeName(String type) {
        switch (type) {
            case "SALES": return "销售合同";
            case "PURCHASE": return "采购合同";
            case "SERVICE": return "服务合同";
            case "NDA": return "保密协议";
            default: return "其他合同";
        }
    }
}
