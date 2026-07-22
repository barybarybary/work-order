package com.itheima.workorder1.ai.service.impl;

import com.itheima.workorder1.ai.dto.ApprovalInsightResponse;
import com.itheima.workorder1.ai.service.AIApprovalService;
import com.itheima.workorder1.ai.util.AIResponseParser;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import com.itheima.workorder1.approval.dto.ApprovalRecordVO;
import com.itheima.workorder1.approval.entity.ApprovalInstance;
import com.itheima.workorder1.approval.entity.ApprovalTemplate;
import com.itheima.workorder1.approval.repository.ApprovalInstanceRepository;
import com.itheima.workorder1.approval.repository.ApprovalTemplateRepository;
import com.itheima.workorder1.approval.service.ApprovalService;
import com.itheima.workorder1.dto.UserVO;
import com.itheima.workorder1.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * AI 审批服务实现
 * <p>
 * 所有 AI 调用都包裹在 try-catch 中，失败时返回空结果。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AIApprovalServiceImpl implements AIApprovalService {

    @Qualifier("approvalChatClient")
    private final ChatClient approvalChatClient;

    private final ApprovalService approvalService;
    private final ApprovalInstanceRepository approvalInstanceRepository;
    private final ApprovalTemplateRepository approvalTemplateRepository;
    private final UserService userService;

    // ======================== 审批分析 ========================

    @Override
    public ApprovalInsightResponse generateInsight(Long instanceId, Long currentUserId) {
        try {
            return doGenerateInsight(instanceId, currentUserId);
        } catch (Exception e) {
            log.warn("[AI 审批分析] 调用失败: {}", e.getMessage());
            return ApprovalInsightResponse.empty();
        }
    }

    private ApprovalInsightResponse doGenerateInsight(Long instanceId, Long currentUserId) {
        // 1. 获取审批实例详情
        ApprovalInstanceVO instance = approvalService.findById(instanceId, currentUserId);

        // 2. 获取模板信息
        ApprovalTemplate template = approvalTemplateRepository.findById(instance.getTemplateId())
                .orElse(null);
        String templateName = template != null ? template.getName() : "未知模板";
        String category = template != null && template.getCategory() != null
                ? template.getCategory() : "UNKNOWN";

        // 3. 查询同类历史案例（同模板，最近 20 条已完成的）
        Pageable top20 = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt"));
        List<ApprovalInstance> similarInstances = approvalInstanceRepository
                .findAll((root, query, cb) -> cb.and(
                        cb.equal(root.get("templateId"), instance.getTemplateId()),
                        cb.notEqual(root.get("id"), instanceId),
                        root.get("status").in("APPROVED", "REJECTED")
                ), top20)
                .getContent();

        // 4. 构建上下文消息
        String contextMessage = buildInsightContext(instance, templateName, category, similarInstances);

        // 5. 调用 AI
        String raw = approvalChatClient.prompt()
                .user(contextMessage)
                .call()
                .content();
        log.info("[AI 审批分析] instanceId={}, 原始响应长度: {}", instanceId,
                raw != null ? raw.length() : 0);

        // 6. 解析响应
        ApprovalInsightResponse response = AIResponseParser.parse(raw, ApprovalInsightResponse.class);
        if (response == null) {
            log.warn("[AI 审批分析] JSON 解析失败，返回空结果");
            return ApprovalInsightResponse.empty();
        }

        log.info("[AI 审批分析] instanceId={}, recommendation={}, riskFlags={}",
                instanceId, response.getRecommendation(),
                response.getRiskFlags() != null ? response.getRiskFlags().size() : 0);
        return response;
    }

    /**
     * 构建审批分析上下文消息
     */
    private String buildInsightContext(ApprovalInstanceVO instance, String templateName,
                                        String category, List<ApprovalInstance> similarInstances) {
        StringBuilder sb = new StringBuilder();

        // 审批单信息
        sb.append("## 审批单信息\n");
        sb.append("模板：").append(templateName).append("\n");
        sb.append("类别：").append(category).append("\n");
        sb.append("标题：").append(instance.getTitle()).append("\n");
        if (instance.getApplicantName() != null) {
            sb.append("申请人：").append(instance.getApplicantName());
            if (instance.getApplicantDepartment() != null) {
                sb.append("（").append(instance.getApplicantDepartment()).append("）");
            }
            sb.append("\n");
        }
        sb.append("表单数据：").append(instance.getFormData()).append("\n");
        sb.append("状态：").append(instance.getStatus()).append("\n");
        sb.append("\n");

        // 审批历史
        if (instance.getRecords() != null && !instance.getRecords().isEmpty()) {
            sb.append("## 审批历史\n");
            for (ApprovalRecordVO r : instance.getRecords()) {
                String actionDesc;
                if (r.getAction() == null) {
                    actionDesc = "待审批";
                } else {
                    actionDesc = switch (r.getAction()) {
                        case "APPROVE" -> "已通过";
                        case "REJECT" -> "已驳回";
                        default -> r.getAction();
                    };
                }
                sb.append("- ").append(r.getApproverName())
                        .append("：").append(actionDesc);
                if (r.getComment() != null && !r.getComment().isBlank()) {
                    sb.append("（").append(r.getComment()).append("）");
                }
                sb.append("\n");
            }
            sb.append("\n");
        }

        // 同类历史案例
        sb.append("## 同类历史案例（最近 20 条）\n");
        if (similarInstances.isEmpty()) {
            sb.append("（无同类历史案例）\n");
        } else {
            for (ApprovalInstance si : similarInstances) {
                UserVO applicant = userService.findById(si.getApplicantId());
                sb.append("- ").append(si.getTitle())
                        .append(" [").append("APPROVED".equals(si.getStatus()) ? "已通过" : "已驳回").append("]")
                        .append("（申请人：").append(applicant.getUsername()).append("）")
                        .append("\n");
            }
        }
        sb.append("\n");

        sb.append("""

                请根据以上信息进行风险分析，严格按以下 JSON 格式返回（不要包含其他文字，不要用 markdown 代码块包裹）：
                {
                  "summary": "用1-3句话概括该审批申请的内容",
                  "riskFlags": [
                    {
                      "level": "INFO|WARNING|CRITICAL",
                      "field": "相关字段名",
                      "description": "风险描述"
                    }
                  ],
                  "recommendation": "建议通过|建议驳回|需要进一步核实",
                  "reasoning": "给出该建议的判断依据，1-3句话"
                }
                注意：riskFlags 如果没有风险可以为空数组 []。""");
        return sb.toString();
    }
}
