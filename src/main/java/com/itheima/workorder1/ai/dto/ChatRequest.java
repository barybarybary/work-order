package com.itheima.workorder1.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 对话请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {

    @NotBlank(message = "消息不能为空")
    private String message;

    /** 会话 ID，为空则自动创建新会话 */
    private String conversationId;
}
