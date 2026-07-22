package com.itheima.workorder1.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

/**
 * 审批分析响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApprovalInsightResponse {

    /** 申请内容 1-3 句话概括 */
    private String summary;
    /** 风险标记列表 */
    private List<RiskFlag> riskFlags;
    /** 审批建议：建议通过 / 建议驳回 / 需要进一步核实 */
    private String recommendation;
    /** 判断依据 */
    private String reasoning;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiskFlag {
        /** INFO / WARNING / CRITICAL */
        private String level;
        /** 相关字段名，如 totalAmount、days */
        private String field;
        /** 风险描述 */
        private String description;
    }

    /** AI 不可用时返回的空结果 */
    public static ApprovalInsightResponse empty() {
        ApprovalInsightResponse r = new ApprovalInsightResponse();
        r.setSummary("AI 服务暂时不可用");
        r.setRiskFlags(Collections.emptyList());
        r.setRecommendation("请根据经验判断");
        r.setReasoning("AI 服务暂时不可用，无法提供分析");
        return r;
    }
}
