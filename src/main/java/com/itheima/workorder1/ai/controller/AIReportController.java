package com.itheima.workorder1.ai.controller;

import com.itheima.workorder1.ai.dto.ReportGenerateRequest;
import com.itheima.workorder1.ai.service.AIReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI 报表生成接口
 * <ul>
 *   <li>POST /api/ai/report/weekly   — SSE 流式生成工单周报（别名，推荐）</li>
 *   <li>POST /api/ai/report/generate — SSE 流式生成工单报表</li>
 * </ul>
 */
@Slf4j
@RestController
@ConditionalOnExpression("!'${spring.ai.openai.api-key:disabled}'.equals('disabled')")
@RequestMapping("/api/ai/report")
@RequiredArgsConstructor
public class AIReportController {

    private final AIReportService aiReportService;

    /**
     * 生成工单周报（推荐使用的别名）
     */
    @PostMapping(value = "/weekly", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter weekly(@RequestBody ReportGenerateRequest request,
                             Authentication authentication) {
        return doGenerate(request, authentication);
    }

    /**
     * 生成工单报表（SSE 流式输出）
     */
    @PostMapping(value = "/generate", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter generate(@RequestBody ReportGenerateRequest request,
                               Authentication authentication) {
        return doGenerate(request, authentication);
    }

    private SseEmitter doGenerate(ReportGenerateRequest request, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        String role = extractRole(authentication);
        log.info("[AI 报表] userId={}, scope={}, start={}, end={}",
                userId, request.getScope(), request.getStartDate(), request.getEndDate());
        return aiReportService.generateReport(request, userId, role);
    }

    private String extractRole(Authentication auth) {
        if (auth != null && auth.getAuthorities() != null && !auth.getAuthorities().isEmpty()) {
            for (GrantedAuthority ga : auth.getAuthorities()) {
                return ga.getAuthority().replace("ROLE_", "");
            }
        }
        return "USER";
    }
}
