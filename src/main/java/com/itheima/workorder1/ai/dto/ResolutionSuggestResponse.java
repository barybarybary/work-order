package com.itheima.workorder1.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

/**
 * 辅助处理响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ResolutionSuggestResponse {

    private List<Suggestion> suggestions;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Suggestion {
        /** 步骤化的解决方案文本 */
        private String content;
        /** 引用的知识库文章 ID */
        private List<Long> sourceIds;
        /** 引用的知识库文章标题 */
        private List<String> sources;
        /** 相关性评分 0.0-1.0 */
        private Double relevance;
    }

    /** AI 不可用时返回的空结果 */
    public static ResolutionSuggestResponse empty() {
        ResolutionSuggestResponse r = new ResolutionSuggestResponse();
        r.setSuggestions(Collections.emptyList());
        return r;
    }
}
