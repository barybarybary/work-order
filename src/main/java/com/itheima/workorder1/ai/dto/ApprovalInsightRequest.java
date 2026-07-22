package com.itheima.workorder1.ai.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 审批分析请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalInsightRequest {

    @NotNull(message = "审批实例 ID 不能为空")
    private Long instanceId;
}
