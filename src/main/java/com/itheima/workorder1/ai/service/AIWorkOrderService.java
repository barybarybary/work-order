package com.itheima.workorder1.ai.service;

import com.itheima.workorder1.ai.dto.AutoAssignRequest;
import com.itheima.workorder1.ai.dto.AutoAssignResponse;
import com.itheima.workorder1.ai.dto.EnrichRequest;
import com.itheima.workorder1.ai.dto.EnrichResponse;
import com.itheima.workorder1.ai.dto.ResolutionSuggestRequest;
import com.itheima.workorder1.ai.dto.ResolutionSuggestResponse;

/**
 * AI 工单服务接口
 * 提供智能分诊、辅助处理和智能填写功能
 */
public interface AIWorkOrderService {

    /**
     * 智能分诊：根据工单标题和内容，建议类型、优先级和处理人
     */
    AutoAssignResponse suggestAssign(AutoAssignRequest request);

    /**
     * 辅助处理：根据工单上下文和知识库，生成解决方案建议
     */
    ResolutionSuggestResponse suggestResolutions(ResolutionSuggestRequest request, Long currentUserId, String currentRole);

    /**
     * 智能填写：将用户简略的工单描述扩展为专业工单内容
     */
    EnrichResponse enrich(EnrichRequest request);
}
