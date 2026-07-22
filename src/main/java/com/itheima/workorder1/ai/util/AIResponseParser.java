package com.itheima.workorder1.ai.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

/**
 * AI 响应解析工具
 * <p>
 * 处理 LLM 返回的 JSON 常见问题：
 * - markdown 代码块包裹
 * - 前后多余文本
 * - 轻微格式错误
 */
@Slf4j
public final class AIResponseParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private AIResponseParser() {}

    /**
     * 解析 AI 返回的 JSON 字符串为指定类型
     *
     * @param raw    AI 原始返回
     * @param clazz  目标类型
     * @param <T>    泛型
     * @return 解析后的对象，失败返回 null
     */
    public static <T> T parse(String raw, Class<T> clazz) {
        if (raw == null || raw.isBlank()) {
            log.warn("[AI Parser] 输入为空");
            return null;
        }

        String json = extractJson(raw);
        try {
            return MAPPER.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.warn("[AI Parser] JSON 解析失败: {}, raw={}", e.getMessage(), raw.substring(0, Math.min(200, raw.length())));
            return null;
        }
    }

    /**
     * 从 AI 原始返回中提取 JSON 字符串
     * 处理 markdown 代码块、前后多余内容
     */
    static String extractJson(String raw) {
        String trimmed = raw.trim();

        // 1. 尝试提取 markdown 代码块中的 JSON
        //    ```json ... ``` 或 ``` ... ```
        if (trimmed.contains("```")) {
            int start = trimmed.indexOf("```");
            int end = trimmed.lastIndexOf("```");
            if (start != end) {
                // 跳过第一行的 ```json
                int contentStart = trimmed.indexOf('\n', start);
                if (contentStart == -1) contentStart = start + 3;
                else contentStart = contentStart + 1;
                String block = trimmed.substring(contentStart, end).trim();
                // 去掉可能的语言标识残留
                if (block.startsWith("json")) {
                    block = block.substring(4).trim();
                }
                return block;
            }
        }

        // 2. 尝试找第一个 { 到最后一个 }
        int firstBrace = trimmed.indexOf('{');
        int lastBrace = trimmed.lastIndexOf('}');
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1);
        }

        // 3. 原样返回
        return trimmed;
    }
}
