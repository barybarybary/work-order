package com.itheima.workorder1.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 智能填写请求
 * <p>
 * 用户只需提供简略的标题或内容，AI 将其扩展为专业工单描述。
 * title 和 content 至少提供一个。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EnrichRequest {

    /** 用户输入的原始标题（可选） */
    private String title;

    /** 用户输入的原始描述（可选） */
    private String content;
}
