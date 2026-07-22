package com.itheima.workorder1.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 智能填写响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EnrichResponse {

    /** AI 润色后的标题 */
    private String suggestedTitle;

    /** AI 扩展后的结构化内容（Markdown 格式） */
    private String suggestedContent;

    /** AI 建议的工单类型 */
    private String suggestedType;

    /** AI 建议的优先级: LOW/MEDIUM/HIGH/URGENT */
    private String suggestedPriority;

    /** AI 的推理/说明 */
    private String reason;

    /** AI 不可用时返回的空结果 */
    public static EnrichResponse empty() {
        EnrichResponse r = new EnrichResponse();
        r.setReason("AI 服务暂时不可用，请手动填写");
        return r;
    }
}
