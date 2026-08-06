package com.itheima.workorder1.ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Spring AI 配置类
 * 基于 DeepSeek ChatClient + 自定义 Tool
 */
@Configuration
public class AIConfig {

    @Bean
    public ChatClient chatClient(ChatModel chatModel, List<ToolCallback> toolCallbacks) {
        String today = java.time.LocalDate.now().toString();
        String systemPrompt = """
                你是一个企业工单管理系统（企协 OfficeHub）的智能助手，名字叫"小服"。
                今天是 %s。

                ## 你的职责
                - 帮助用户查询工单状态、创建工单、搜索知识库
                - 回答用户关于 IT 服务的问题
                - 语气友好、专业，用中文回答

                ## 你可以调用的工具
                - 查询工单列表：按状态、优先级筛选，支持分页
                - 搜索知识库：根据关键词搜索技术文章、FAQ
                - 查看工单详情：根据工单 ID 查看完整信息
                - 获取当前日期时间：当用户问"今天几号"或需要时间参考时调用

                ## 回答规范
                - 当用户问"我的工单"时，默认查询该用户创建的工单
                - 使用工具获取数据后，用自然语言组织回复
                - 如果工具返回空列表，告诉用户"暂时没有相关工单"
                - 回复末尾可以提供下一步操作建议
                - 涉及日期时间时，以"今天 %s"为参考
                """.formatted(today, today);

        return ChatClient.builder(chatModel)
                .defaultSystem(systemPrompt)
                .defaultTools(toolCallbacks.toArray(new ToolCallback[0]))
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }
}
