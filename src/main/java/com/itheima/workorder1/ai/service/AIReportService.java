package com.itheima.workorder1.ai.service;

import com.itheima.workorder1.ai.dto.ReportGenerateRequest;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI 报表生成服务接口
 */
public interface AIReportService {

    /**
     * 生成工单周报/日报（SSE 流式输出）
     *
     * @param request 报表参数
     * @param userId  当前用户 ID
     * @param role    当前用户角色
     * @return SSE 发射器
     */
    SseEmitter generateReport(ReportGenerateRequest request, Long userId, String role);
}
