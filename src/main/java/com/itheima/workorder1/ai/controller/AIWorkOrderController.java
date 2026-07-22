package com.itheima.workorder1.ai.controller;

import com.itheima.workorder1.ai.dto.AutoAssignRequest;
import com.itheima.workorder1.ai.dto.AutoAssignResponse;
import com.itheima.workorder1.ai.dto.EnrichRequest;
import com.itheima.workorder1.ai.dto.EnrichResponse;
import com.itheima.workorder1.ai.dto.ResolutionSuggestRequest;
import com.itheima.workorder1.ai.dto.ResolutionSuggestResponse;
import com.itheima.workorder1.ai.service.AIWorkOrderService;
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
 * AI 工单功能接口
 * <ul>
 *   <li>POST /api/ai/work-order/auto-assign — 智能分诊</li>
 *   <li>POST /api/ai/work-order/resolution-suggest — 辅助处理建议</li>
 *   <li>POST /api/ai/work-order/enrich — 智能填写/润色</li>
 * </ul>
 */
@Slf4j
@RestController
@ConditionalOnExpression("!'${spring.ai.openai.api-key:disabled}'.equals('disabled')")
@RequestMapping("/api/ai/work-order")
@RequiredArgsConstructor
public class AIWorkOrderController {

    private final AIWorkOrderService aiWorkOrderService;

    /**
     * 智能分诊：根据标题和内容建议工单类型、优先级、处理人
     */
    @PostMapping("/auto-assign")
    public Result<AutoAssignResponse> autoAssign(@Valid @RequestBody AutoAssignRequest request) {
        log.info("[AI 分诊] 收到请求: title={}", request.getTitle());
        AutoAssignResponse response = aiWorkOrderService.suggestAssign(request);
        return Result.ok(response);
    }

    /**
     * 辅助处理：根据工单上下文和知识库生成解决方案建议
     */
    @PostMapping("/resolution-suggest")
    public Result<ResolutionSuggestResponse> resolutionSuggest(
            @Valid @RequestBody ResolutionSuggestRequest request,
            Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        String role = extractRole(authentication);
        log.info("[AI 辅助处理] userId={}, workOrderId={}", userId, request.getWorkOrderId());
        ResolutionSuggestResponse response = aiWorkOrderService.suggestResolutions(request, userId, role);
        return Result.ok(response);
    }

    /**
     * 智能填写：将用户简略的工单描述扩展为专业工单内容
     */
    @PostMapping("/enrich")
    public Result<EnrichResponse> enrich(@Valid @RequestBody EnrichRequest request) {
        log.info("[AI 智能填写] 收到请求: title={}, content={}",
                request.getTitle(),
                request.getContent() != null ? request.getContent().substring(0, Math.min(50, request.getContent().length())) : null);
        EnrichResponse response = aiWorkOrderService.enrich(request);
        return Result.ok(response);
    }

    private String extractRole(Authentication auth) {
        if (auth != null && auth.getAuthorities() != null && !auth.getAuthorities().isEmpty()) {
            return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        }
        return "USER";
    }
}
