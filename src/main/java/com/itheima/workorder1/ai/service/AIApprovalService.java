package com.itheima.workorder1.ai.service;

import com.itheima.workorder1.ai.dto.ApprovalInsightResponse;

/**
 * AI 审批服务接口
 * 提供审批智能分析功能
 */
public interface AIApprovalService {

    /**
     * 审批智能分析：根据审批实例和同类历史数据，给出风险分析和审批建议
     */
    ApprovalInsightResponse generateInsight(Long instanceId, Long currentUserId);
}
