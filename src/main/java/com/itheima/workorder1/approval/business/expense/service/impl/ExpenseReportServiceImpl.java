package com.itheima.workorder1.approval.business.expense.service.impl;

import com.itheima.workorder1.approval.business.expense.dto.*;
import com.itheima.workorder1.approval.business.expense.entity.ExpenseItem;
import com.itheima.workorder1.approval.business.expense.entity.ExpenseReport;
import com.itheima.workorder1.approval.business.expense.repository.ExpenseItemRepository;
import com.itheima.workorder1.approval.business.expense.repository.ExpenseReportRepository;
import com.itheima.workorder1.approval.business.expense.service.ExpenseReportService;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExpenseReportServiceImpl implements ExpenseReportService {

    private final ExpenseReportRepository reportRepository;
    private final ExpenseItemRepository itemRepository;
    private final ApprovalService approvalService;
    private final ApprovalInstanceRepository approvalInstanceRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public ExpenseReportVO submit(ExpenseReportDTO dto, Long applicantId) {
        // 1. 构建审批标题
        String applicantName = userRepository.findById(applicantId)
                .map(User::getUsername).orElse("未知");
        String title = applicantName + "的" + getCategoryName(dto.getCategory())
                + "报销申请（¥" + dto.getTotalAmount() + "）";

        // 2. 构建表单数据
        String formData = String.format(
                "{\"category\":\"%s\",\"totalAmount\":%.2f,\"description\":\"%s\",\"itemCount\":%d}",
                dto.getCategory(), dto.getTotalAmount(),
                dto.getDescription() != null ? dto.getDescription() : "",
                dto.getItems().size());

        // 3. 提交审批
        SubmitApprovalDTO approvalDTO = new SubmitApprovalDTO();
        approvalDTO.setTemplateId(dto.getTemplateId());
        approvalDTO.setTitle(title);
        approvalDTO.setFormData(formData);
        ApprovalInstanceVO approval = approvalService.submit(approvalDTO, applicantId);

        // 4. 创建报销单
        ExpenseReport report = ExpenseReport.builder()
                .approvalInstanceId(approval.getId())
                .applicantId(applicantId)
                .category(dto.getCategory())
                .totalAmount(dto.getTotalAmount())
                .description(dto.getDescription())
                .build();
        report = reportRepository.save(report);
        final Long reportId = report.getId();

        // 5. 创建费用明细
        List<ExpenseItem> items = dto.getItems().stream().map(itemDTO ->
                ExpenseItem.builder()
                        .reportId(reportId)
                        .itemName(itemDTO.getItemName())
                        .amount(itemDTO.getAmount())
                        .receiptUrl(itemDTO.getReceiptUrl())
                        .build()
        ).collect(Collectors.toList());
        itemRepository.saveAll(items);

        // 6. 组装返回
        ExpenseReportVO vo = ExpenseReportVO.fromEntity(report);
        vo.setApplicantName(applicantName);
        vo.setItems(items.stream().map(ExpenseItemVO::fromEntity).collect(Collectors.toList()));
        vo.setApproval(approval);
        return vo;
    }

    @Override
    public PageResult<ExpenseReportVO> findMyReports(Long applicantId, Pageable pageable) {
        Page<ExpenseReport> page = reportRepository.findByApplicantIdOrderByCreatedAtDesc(applicantId, pageable);
        return toExpenseVOPage(page);
    }

    @Override
    public PageResult<ExpenseReportVO> findAllReports(Pageable pageable, String category, String status, String keyword) {
        Specification<ExpenseReport> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.isNotBlank(category)) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (StringUtils.isNotBlank(keyword)) {
                String pattern = "%" + keyword + "%";
                // 按描述搜索
                Predicate descLike = cb.like(root.get("description"), pattern);
                // 按申请人姓名搜索：先查匹配的 userId，再过滤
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

        Page<ExpenseReport> page = reportRepository.findAll(spec, pageable);
        return toExpenseVOPage(page);
    }

    @Override
    public ExpenseReportVO findById(Long id, Long currentUserId) {
        ExpenseReport report = reportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("报销申请不存在"));

        ExpenseReportVO vo = ExpenseReportVO.fromEntity(report);

        // 费用明细
        List<ExpenseItem> items = itemRepository.findByReportIdOrderByCreatedAtAsc(id);
        vo.setItems(items.stream().map(ExpenseItemVO::fromEntity).collect(Collectors.toList()));

        // 申请人信息
        userRepository.findById(report.getApplicantId()).ifPresent(u -> {
            vo.setApplicantName(u.getUsername());
            vo.setApplicantDepartment(u.getDepartment());
        });

        // 审批进度
        ApprovalInstanceVO approval = approvalService.findById(report.getApprovalInstanceId(), currentUserId);
        vo.setApproval(approval);

        return vo;
    }

    /** 统一转换 Page<ExpenseReport> → PageResult<ExpenseReportVO>，并填充申请人姓名 + 审批状态 */
    private PageResult<ExpenseReportVO> toExpenseVOPage(Page<ExpenseReport> page) {
        Set<Long> userIds = page.getContent().stream()
                .map(ExpenseReport::getApplicantId).collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));

        // 批量加载审批实例，获取状态
        Set<Long> approvalIds = page.getContent().stream()
                .map(ExpenseReport::getApprovalInstanceId).collect(Collectors.toSet());
        Map<Long, String> approvalStatuses = approvalInstanceRepository.findAllById(approvalIds).stream()
                .collect(Collectors.toMap(ApprovalInstance::getId, ApprovalInstance::getStatus, (a, b) -> a));

        return PageResult.of(page.map(r -> {
            ExpenseReportVO vo = ExpenseReportVO.fromEntity(r);
            vo.setApplicantName(userNames.getOrDefault(r.getApplicantId(), "未知"));
            vo.setStatus(approvalStatuses.getOrDefault(r.getApprovalInstanceId(), "DRAFT"));
            return vo;
        }));
    }

    private String getCategoryName(String category) {
        switch (category) {
            case "TRAVEL": return "差旅费";
            case "OFFICE": return "办公用品";
            case "ENTERTAIN": return "招待费";
            case "TRANSPORT": return "交通费";
            default: return "其他";
        }
    }
}
