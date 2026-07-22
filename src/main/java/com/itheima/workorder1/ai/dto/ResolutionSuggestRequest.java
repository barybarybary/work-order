package com.itheima.workorder1.ai.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 辅助处理请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResolutionSuggestRequest {

    @NotNull(message = "工单 ID 不能为空")
    private Long workOrderId;
}
