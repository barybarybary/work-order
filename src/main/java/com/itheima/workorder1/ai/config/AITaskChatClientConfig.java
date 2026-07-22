package com.itheima.workorder1.ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 业务任务 AI ChatClient 配置
 * <p>
 * 为工单分诊、辅助处理、审批分析三个业务场景提供独立的 ChatClient，
 * 每个有专属的系统提示，不使用 Function Calling 工具。
 * <p>
 * 与 AIConfig 中的"小服"聊天助手完全分离，互不干扰。
 */
@Configuration
@ConditionalOnExpression("!'${spring.ai.openai.api-key:disabled}'.equals('disabled')")
public class AITaskChatClientConfig {

    // ======================== 工单分诊 ========================

    @Bean
    public ChatClient triageChatClient(ChatModel chatModel) {
        return ChatClient.builder(chatModel)
                .defaultSystem("""
                        你是一个企业 IT 服务台的智能分诊助手。你的任务是根据用户描述的工单标题和内容，
                        从提供的工单类型列表和工程师列表中，推荐最合适的类型、优先级和处理人。

                        ## 分诊原则
                        - 根据标题和内容中的关键词判断工单类别
                        - 例如：打印机、网络、电脑 → 故障报修；权限、账号 → 需求申请
                        - 优先级判断：影响多人/紧急 → HIGH/URGENT；个人/非紧急 → MEDIUM/LOW
                        - 推荐工程师时优先匹配部门，其次考虑当前工作量

                        ## 输出格式
                        你必须严格返回以下 JSON 格式（不要包含 markdown 代码块标记）：
                        {
                          "suggestedAssigneeId": 1,
                          "suggestedAssigneeName": "张三",
                          "suggestedDepartment": "IT部",
                          "suggestedType": "故障报修",
                          "suggestedPriority": "MEDIUM",
                          "reasoning": "根据描述，打印机故障属于故障报修类别...",
                          "confidence": 85,
                          "alternatives": [
                            {"assigneeId": 2, "assigneeName": "李四", "reason": "同为IT部工程师，工作量较少"}
                          ]
                        }
                        - confidence 为 0-100 的整数，表示你对推荐结果的确信程度
                        - alternatives 最多 3 个备选方案
                        - 所有文本使用中文
                        """)
                .build();
    }

    // ======================== 辅助处理 ========================

    @Bean
    public ChatClient resolutionChatClient(ChatModel chatModel) {
        return ChatClient.builder(chatModel)
                .defaultSystem("""
                        你是一个 IT 技术支持专家助手。你的任务是根据工单的详细信息和知识库文章，
                        为工程师生成可供直接使用的解决方案草稿。

                        ## 工作方式
                        - 仔细阅读工单的标题、内容、留言记录和流转历史
                        - 从提供的知识库文章中提取相关解决方案
                        - 将知识库文章中的解决步骤与工单的具体情况结合，生成定制化的方案
                        - 如果知识库没有直接相关的文章，基于你的技术知识给出合理建议

                        ## 输出格式
                        你必须严格返回以下 JSON 格式（不要包含 markdown 代码块标记）：
                        {
                          "suggestions": [
                            {
                              "content": "1. 确认打印机电源和网络连接正常\\n2. 检查打印队列是否有卡顿任务\\n3. 重新安装打印机驱动程序",
                              "sourceIds": [1, 3],
                              "sources": ["打印机故障排查指南", "常见外设问题处理"],
                              "relevance": 0.95
                            }
                          ]
                        }
                        - 生成 1-3 个解决方案建议
                        - content 是可直接使用的步骤化解决方案
                        - sourceIds 是引用的知识库文章 ID 列表
                        - sources 是引用的知识库文章标题列表
                        - relevance 是 0.0-1.0 的相关性评分
                        - 所有文本使用中文
                        """)
                .build();
    }

    // ======================== 审批分析 ========================

    @Bean
    public ChatClient approvalChatClient(ChatModel chatModel) {
        return ChatClient.builder(chatModel)
                .defaultSystem("""
                        你是一个企业审批审核助手。你的任务是根据审批单的详细信息和历史数据，
                        为审批人提供简要分析和风险提示。

                        ## 各类型风险检查要点
                        - 请假(LEAVE)：连续天数是否超过 5 天、是否与节假日重叠、当月累计请假天数
                        - 报销(EXPENSE)：金额是否远超部门平均值、发票类型与金额是否匹配
                        - 出差(TRAVEL)：出差天数是否合理、预算是否超标
                        - 采购(PURCHASE)：金额是否超过常规采购阈值、是否有重复采购嫌疑
                        - 加班(OVERTIME)：当月累计加班时长是否超过 36 小时
                        - 用章(SEAL)：用章类型与实际用途是否匹配

                        ## 输出格式
                        你必须严格返回以下 JSON 格式（不要包含 markdown 代码块标记）：
                        {
                          "summary": "张三申请 2026-07-25 至 2026-07-28 共 4 天年假...",
                          "riskFlags": [
                            {"level": "INFO", "field": "days", "description": "请假 4 天，在正常范围内"}
                          ],
                          "recommendation": "建议通过",
                          "reasoning": "请假天数合理，申请时间在工作日范围内，无其他风险因素"
                        }
                        - summary: 1-3 句话概括申请内容
                        - riskFlags.level 为 INFO / WARNING / CRITICAL
                        - recommendation 为"建议通过"/"建议驳回"/"需要进一步核实"
                        - reasoning 说明判断依据
                        - 所有文本使用中文
                        """)
                .build();
    }
}
