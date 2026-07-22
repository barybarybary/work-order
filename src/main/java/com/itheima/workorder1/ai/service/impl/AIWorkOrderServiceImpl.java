package com.itheima.workorder1.ai.service.impl;

import com.itheima.workorder1.ai.dto.AutoAssignRequest;
import com.itheima.workorder1.ai.dto.AutoAssignResponse;
import com.itheima.workorder1.ai.dto.EnrichRequest;
import com.itheima.workorder1.ai.dto.EnrichResponse;
import com.itheima.workorder1.ai.dto.ResolutionSuggestRequest;
import com.itheima.workorder1.ai.dto.ResolutionSuggestResponse;
import com.itheima.workorder1.ai.service.AIWorkOrderService;
import com.itheima.workorder1.ai.util.AIResponseParser;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.KnowledgeArticleVO;
import com.itheima.workorder1.dto.WorkOrderVO;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.entity.WorkOrderType;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.repository.WorkOrderRepository;
import com.itheima.workorder1.repository.WorkOrderTypeRepository;
import com.itheima.workorder1.service.KnowledgeService;
import com.itheima.workorder1.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * AI 工单服务实现
 * <p>
 * 所有 AI 调用都包裹在 try-catch 中，失败时返回空结果，
 * 确保 AI 不可用时不影响业务流程。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AIWorkOrderServiceImpl implements AIWorkOrderService {

    @Qualifier("triageChatClient")
    private final ChatClient triageChatClient;

    @Qualifier("resolutionChatClient")
    private final ChatClient resolutionChatClient;

    private final WorkOrderTypeRepository workOrderTypeRepository;
    private final UserRepository userRepository;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderService workOrderService;
    private final KnowledgeService knowledgeService;

    // ======================== 智能分诊 ========================

    @Override
    public AutoAssignResponse suggestAssign(AutoAssignRequest request) {
        try {
            return doSuggestAssign(request);
        } catch (Exception e) {
            log.warn("[AI 分诊] 调用失败: {}", e.getMessage());
            return AutoAssignResponse.empty();
        }
    }

    private AutoAssignResponse doSuggestAssign(AutoAssignRequest request) {
        // 1. 获取上下文数据
        List<WorkOrderType> types = workOrderTypeRepository.findByStatusOrderBySortOrderAsc("ENABLED");
        List<User> engineers = userRepository.findByRoleAndAccountStatus("ENGINEER", "ENABLED");

        // 2. 构建上下文消息
        String contextMessage = buildTriageContext(request.getTitle(), request.getContent(), types, engineers);

        // 3. 调用 AI
        String raw = triageChatClient.prompt()
                .user(contextMessage)
                .call()
                .content();
        log.info("[AI 分诊] 原始响应长度: {}", raw != null ? raw.length() : 0);

        // 4. 解析响应
        AutoAssignResponse response = AIResponseParser.parse(raw, AutoAssignResponse.class);
        if (response == null) {
            log.warn("[AI 分诊] JSON 解析失败，返回空结果");
            return AutoAssignResponse.empty();
        }

        // 5. 补全工程师名称和部门（AI 可能只返回了 ID）
        if (response.getSuggestedAssigneeId() != null) {
            engineers.stream()
                    .filter(e -> e.getId().equals(response.getSuggestedAssigneeId()))
                    .findFirst()
                    .ifPresent(e -> {
                        if (response.getSuggestedAssigneeName() == null) {
                            response.setSuggestedAssigneeName(e.getUsername());
                        }
                        if (response.getSuggestedDepartment() == null) {
                            response.setSuggestedDepartment(e.getDepartment());
                        }
                    });
        }

        // 补全备选方案的名称
        if (response.getAlternatives() != null) {
            for (AutoAssignResponse.Alternative alt : response.getAlternatives()) {
                if (alt.getAssigneeName() == null && alt.getAssigneeId() != null) {
                    engineers.stream()
                            .filter(e -> e.getId().equals(alt.getAssigneeId()))
                            .findFirst()
                            .ifPresent(e -> alt.setAssigneeName(e.getUsername()));
                }
            }
        }

        log.info("[AI 分诊] 建议: type={}, priority={}, assignee={}, confidence={}",
                response.getSuggestedType(), response.getSuggestedPriority(),
                response.getSuggestedAssigneeName(), response.getConfidence());
        return response;
    }

    /**
     * 构建分诊上下文消息
     */
    private String buildTriageContext(String title, String content,
                                       List<WorkOrderType> types, List<User> engineers) {
        StringBuilder sb = new StringBuilder();

        // 用户工单信息
        sb.append("## 用户工单\n");
        sb.append("标题：").append(title).append("\n");
        if (content != null && !content.isBlank()) {
            sb.append("内容：").append(content).append("\n");
        }
        sb.append("\n");

        // 可用工单类型
        sb.append("## 可用工单类型\n");
        for (int i = 0; i < types.size(); i++) {
            WorkOrderType t = types.get(i);
            sb.append(i + 1).append(". ").append(t.getName());
            if (t.getDescription() != null && !t.getDescription().isBlank()) {
                sb.append(" - ").append(t.getDescription());
            }
            if (t.getEngineerDept() != null && !t.getEngineerDept().isBlank()) {
                sb.append("（负责部门：").append(t.getEngineerDept()).append("）");
            }
            sb.append("\n");
        }
        sb.append("\n");

        // 可用工程师
        sb.append("## 可用工程师\n");
        for (int i = 0; i < engineers.size(); i++) {
            User e = engineers.get(i);
            long processingCount = workOrderRepository.countProcessingByAssigneeId(e.getId());
            sb.append(i + 1).append(". ").append(e.getUsername())
                    .append("（ID:").append(e.getId()).append("）")
                    .append(" - ").append(e.getDepartment() != null ? e.getDepartment() : "未分配部门")
                    .append(" - 当前处理中工单：").append(processingCount)
                    .append("\n");
        }
        sb.append("\n");

        sb.append("""

                请根据以上信息分析，严格按以下 JSON 格式返回（不要包含其他文字，不要用 markdown 代码块包裹）：
                {
                  "suggestedAssigneeId": 123,
                  "suggestedAssigneeName": "工程师名称",
                  "suggestedDepartment": "所属部门",
                  "suggestedType": "工单类型名称（从可用类型中选）",
                  "suggestedPriority": "LOW|MEDIUM|HIGH|URGENT",
                  "reasoning": "分诊判断依据，1-3句话",
                  "confidence": 85,
                  "alternatives": [
                    {"assigneeId": 456, "assigneeName": "备选工程师", "reason": "备选理由"}
                  ]
                }
                注意：confidence 为 0-100 的整数，alternatives 最多 2 个，如果没有备选可以为空数组 []。""");
        return sb.toString();
    }

    // ======================== 辅助处理 ========================

    @Override
    public ResolutionSuggestResponse suggestResolutions(ResolutionSuggestRequest request,
                                                         Long currentUserId, String currentRole) {
        try {
            return doSuggestResolutions(request, currentUserId, currentRole);
        } catch (Exception e) {
            log.warn("[AI 辅助处理] 调用失败: {}", e.getMessage());
            return ResolutionSuggestResponse.empty();
        }
    }

    private ResolutionSuggestResponse doSuggestResolutions(ResolutionSuggestRequest request,
                                                            Long currentUserId, String currentRole) {
        // 1. 获取工单详情
        WorkOrderVO order = workOrderService.findById(request.getWorkOrderId(), currentUserId, currentRole, null);

        // 2. 搜索相关知识库文章
        Pageable top5 = PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"));
        PageResult<KnowledgeArticleVO> knowledgeResult = knowledgeService.findPublished(
                top5, null, order.getTitle());
        List<KnowledgeArticleVO> articles = knowledgeResult.getRecords();

        // 3. 构建上下文消息
        String contextMessage = buildResolutionContext(order, articles);

        // 4. 调用 AI
        String raw = resolutionChatClient.prompt()
                .user(contextMessage)
                .call()
                .content();
        log.info("[AI 辅助处理] 工单={}, 原始响应长度: {}", request.getWorkOrderId(),
                raw != null ? raw.length() : 0);

        // 5. 解析响应
        ResolutionSuggestResponse response = AIResponseParser.parse(raw, ResolutionSuggestResponse.class);
        if (response == null) {
            log.warn("[AI 辅助处理] JSON 解析失败，返回空结果");
            return ResolutionSuggestResponse.empty();
        }

        log.info("[AI 辅助处理] 工单={}, 生成 {} 条建议", request.getWorkOrderId(),
                response.getSuggestions() != null ? response.getSuggestions().size() : 0);
        return response;
    }

    /**
     * 构建辅助处理上下文消息
     */
    private String buildResolutionContext(WorkOrderVO order, List<KnowledgeArticleVO> articles) {
        StringBuilder sb = new StringBuilder();

        // 工单详情
        sb.append("## 工单详情\n");
        sb.append("标题：").append(order.getTitle()).append("\n");
        sb.append("工单编号：").append(order.getOrderNo()).append("\n");
        if (order.getContent() != null) {
            sb.append("内容：").append(order.getContent()).append("\n");
        }
        sb.append("类型：").append(order.getType() != null ? order.getType() : "未分类").append("\n");
        sb.append("优先级：").append(order.getPriority()).append("\n");
        sb.append("状态：").append(order.getStatus()).append("\n");
        if (order.getCreatorName() != null) {
            sb.append("创建人：").append(order.getCreatorName()).append("\n");
        }
        sb.append("\n");

        // 留言记录
        if (order.getComments() != null && !order.getComments().isEmpty()) {
            sb.append("## 留言记录\n");
            order.getComments().forEach(c ->
                    sb.append("- ").append(c.getUsername()).append("：").append(c.getContent()).append("\n"));
            sb.append("\n");
        }

        // 流转记录
        if (order.getHistories() != null && !order.getHistories().isEmpty()) {
            sb.append("## 流转记录\n");
            order.getHistories().forEach(h ->
                    sb.append("- ").append(h.getOperatorName())
                            .append(" 将状态从 ").append(h.getFromStatus())
                            .append(" 变更为 ").append(h.getToStatus())
                            .append(h.getRemark() != null ? "（备注：" + h.getRemark() + "）" : "")
                            .append("\n"));
            sb.append("\n");
        }

        // 知识库文章
        sb.append("## 相关知识库文章\n");
        if (articles.isEmpty()) {
            sb.append("（未找到直接相关的知识库文章）\n");
        } else {
            for (int i = 0; i < articles.size(); i++) {
                KnowledgeArticleVO a = articles.get(i);
                sb.append(i + 1).append(". [").append(a.getTitle()).append("] (ID:").append(a.getId()).append(")\n");
                if (a.getSummary() != null && !a.getSummary().isBlank()) {
                    sb.append("   摘要：").append(a.getSummary()).append("\n");
                }
            }
        }
        sb.append("\n");

        sb.append("""

                请根据以上工单详情和知识库文章，生成 1-3 个解决方案建议，严格按以下 JSON 格式返回（不要包含其他文字，不要用 markdown 代码块包裹）：
                {
                  "suggestions": [
                    {
                      "content": "步骤化的解决方案（Markdown 格式，用有序列表）",
                      "sourceIds": [1, 2],
                      "sources": ["引用的文章标题1", "引用的文章标题2"],
                      "relevance": 0.95
                    }
                  ]
                }
                注意：relevance 为 0.0-1.0 的浮点数表示相关性，sourceIds 和 sources 对应知识库文章的 ID 和标题，如未引用知识库可为空数组。""");
        return sb.toString();
    }

    // ======================== 智能填写 ========================

    @Override
    public EnrichResponse enrich(EnrichRequest request) {
        try {
            return doEnrich(request);
        } catch (Exception e) {
            log.warn("[AI 智能填写] 调用失败: {}", e.getMessage());
            return EnrichResponse.empty();
        }
    }

    private EnrichResponse doEnrich(EnrichRequest request) {
        // 1. 获取可用工单类型列表
        List<WorkOrderType> types = workOrderTypeRepository.findByStatusOrderBySortOrderAsc("ENABLED");

        // 2. 构建上下文消息
        String contextMessage = buildEnrichContext(request.getTitle(), request.getContent(), types);

        // 3. 调用 AI（复用 triageChatClient，与分诊同属工单创建辅助场景）
        String raw = triageChatClient.prompt()
                .user(contextMessage)
                .call()
                .content();
        log.info("[AI 智能填写] 原始响应长度: {}", raw != null ? raw.length() : 0);

        // 4. 解析响应
        EnrichResponse response = AIResponseParser.parse(raw, EnrichResponse.class);
        if (response == null) {
            log.warn("[AI 智能填写] JSON 解析失败，返回空结果");
            return EnrichResponse.empty();
        }

        log.info("[AI 智能填写] 建议类型={}, 建议优先级={}",
                response.getSuggestedType(), response.getSuggestedPriority());
        return response;
    }

    /**
     * 构建智能填写的上下文消息
     */
    private String buildEnrichContext(String title, String content, List<WorkOrderType> types) {
        StringBuilder sb = new StringBuilder();

        sb.append("你是一个企业工单填写助手。用户创建工单时描述往往很简略，");
        sb.append("你需要将简略描述扩展为专业、结构化的工单内容。\n\n");

        // 可用工单类型
        sb.append("## 可用工单类型\n");
        for (int i = 0; i < types.size(); i++) {
            WorkOrderType t = types.get(i);
            sb.append(i + 1).append(". ").append(t.getName());
            if (t.getDescription() != null && !t.getDescription().isBlank()) {
                sb.append(" - ").append(t.getDescription());
            }
            sb.append("\n");
        }
        sb.append("\n");

        // 用户输入
        sb.append("## 用户输入\n");
        if (title != null && !title.isBlank()) {
            sb.append("标题：").append(title).append("\n");
        } else {
            sb.append("标题：（用户未填写）\n");
        }
        if (content != null && !content.isBlank()) {
            sb.append("描述：").append(content).append("\n");
        } else {
            sb.append("描述：（用户未填写）\n");
        }
        sb.append("\n");

        // 要求
        sb.append("## 要求\n");
        sb.append("1. 根据用户输入推测问题类型，从可用工单类型中选择最匹配的作为 suggestedType\n");
        sb.append("2. 合理推测优先级（LOW/MEDIUM/HIGH/URGENT），依据：系统故障、影响多人 → 紧急；个人咨询 → 低\n");
        sb.append("3. suggestedTitle 保持简洁（不超过30字），但要比原标题更准确\n");
        sb.append("4. suggestedContent 采用以下结构化格式，让工程师一眼看懂：\n");
        sb.append("   **问题现象**：（描述具体表现）\n");
        sb.append("   **发生频率**：（如用户未提及，写「待确认」）\n");
        sb.append("   **已尝试措施**：（如用户未提及，写「无」）\n");
        sb.append("   **影响范围**：（推测影响人数或业务范围）\n");
        sb.append("5. 不要凭空编造严重问题，用户没说「蓝屏」就不要写蓝屏\n");
        sb.append("6. 如果用户输入极少（如只写了「电脑坏了」），用合理推测补充，但注明「待确认」\n");
        sb.append("7. reason 字段用 1-2 句话说明你的推理依据\n\n");

        sb.append("请直接返回 JSON 格式（不要用 markdown 代码块包裹）：\n");
        sb.append("{\"suggestedTitle\":\"...\", \"suggestedContent\":\"...\", \"suggestedType\":\"...\", \"suggestedPriority\":\"...\", \"reason\":\"...\"}");

        return sb.toString();
    }
}
