package com.itheima.workorder1.ai.controller;

import com.itheima.workorder1.ai.dto.ApprovalInsightRequest;
import com.itheima.workorder1.ai.dto.ApprovalInsightResponse;
import com.itheima.workorder1.ai.service.AIApprovalService;
import com.itheima.workorder1.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 审批功能接口
 * <ul>
 *   <li>POST /api/ai/approval/insight — 审批智能分析</li>
 * </ul>
 */
@Slf4j
@RestController
@ConditionalOnExpression("!'${spring.ai.openai.api-key:disabled}'.equals('disabled')")
@RequestMapping("/api/ai/approval")
@RequiredArgsConstructor
public class AIApprovalController {

    private final AIApprovalService aiApprovalService;

    /**
     * 审批智能分析：根据审批实例和历史数据，给出风险分析和审批建议
     */
    @PostMapping("/insight")
    public Result<ApprovalInsightResponse> insight(
            @Valid @RequestBody ApprovalInsightRequest request,
            Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        log.info("[AI 审批分析] userId={}, instanceId={}", userId, request.getInstanceId());
        ApprovalInsightResponse response = aiApprovalService.generateInsight(request.getInstanceId(), userId);
        return Result.ok(response);
    }
}
