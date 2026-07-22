package com.itheima.workorder1.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

/**
 * 智能分诊响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AutoAssignResponse {

    private Long suggestedAssigneeId;
    private String suggestedAssigneeName;
    private String suggestedDepartment;
    private String suggestedType;
    private String suggestedPriority;
    private String reasoning;
    private Integer confidence;
    private List<Alternative> alternatives;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Alternative {
        private Long assigneeId;
        private String assigneeName;
        private String reason;
    }

    /** AI 不可用时返回的空结果 */
    public static AutoAssignResponse empty() {
        AutoAssignResponse r = new AutoAssignResponse();
        r.setConfidence(0);
        r.setReasoning("AI 服务暂时不可用，请手动选择");
        r.setAlternatives(Collections.emptyList());
        return r;
    }
}
