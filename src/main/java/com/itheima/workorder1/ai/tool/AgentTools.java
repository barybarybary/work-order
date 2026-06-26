package com.itheima.workorder1.ai.tool;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.KnowledgeArticleVO;
import com.itheima.workorder1.dto.WorkOrderVO;
import com.itheima.workorder1.service.KnowledgeService;
import com.itheima.workorder1.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * AI Agent 可调用的工具函数集合
 * 直接把现有 Service 暴露给 AI，由 AI 决定什么时候调、传什么参数
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentTools {

    private final WorkOrderService workOrderService;
    private final KnowledgeService knowledgeService;

    /**
     * 从 SecurityContext 获取当前登录用户 ID
     */
    private Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Long userId) {
            return userId;
        }
        return null;
    }

    /**
     * 从 SecurityContext 获取当前用户角色
     */
    private String currentRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities() != null && !auth.getAuthorities().isEmpty()) {
            return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        }
        return "USER";
    }

    // ======================== 工单相关工具 ========================

    @Tool(description = "查询当前用户的工单列表。可按状态(PENDING/PROCESSING/COMPLETED/CLOSED)、优先级(LOW/MEDIUM/HIGH/URGENT)、关键词筛选")
    public PageResult<WorkOrderVO> queryMyWorkOrders(
            @ToolParam(description = "工单状态: PENDING(待处理), PROCESSING(处理中), COMPLETED(已完成), CLOSED(已关闭)，不传则查全部") String status,
            @ToolParam(description = "优先级: LOW, MEDIUM, HIGH, URGENT，不传则查全部") String priority,
            @ToolParam(description = "搜索关键词，匹配标题和内容") String keyword,
            @ToolParam(description = "页码，从0开始，默认0") Integer page,
            @ToolParam(description = "每页数量，默认5") Integer size) {

        Long userId = currentUserId();
        int p = page != null ? page : 0;
        int s = size != null ? size : 5;
        Pageable pageable = PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "createdAt"));

        log.info("[AgentTool] queryMyWorkOrders: userId={}, status={}, priority={}, keyword={}", userId, status, priority, keyword);

        // 默认查当前用户的工单
        Long filterCreator = userId;
        PageResult<WorkOrderVO> result = workOrderService.findAll(
                pageable,
                (status != null && !status.isEmpty()) ? status : null,
                (priority != null && !priority.isEmpty()) ? priority : null,
                null,             // type
                filterCreator,    // creatorId = 当前用户
                null,             // assigneeId
                (keyword != null && !keyword.isEmpty()) ? keyword : null,
                userId,
                currentRole(),
                null              // dept
        );

        log.info("[AgentTool] queryMyWorkOrders 返回 {} 条记录", result.getRecords().size());
        return result;
    }

    @Tool(description = "查看指定工单的详细信息，包含留言、流转记录、附件")
    public WorkOrderVO getWorkOrderDetail(
            @ToolParam(description = "工单 ID") Long orderId) {

        Long userId = currentUserId();
        log.info("[AgentTool] getWorkOrderDetail: orderId={}, userId={}", orderId, userId);

        WorkOrderVO vo = workOrderService.findById(orderId, userId, currentRole(), null);
        return vo;
    }

    @Tool(description = "查询分配给当前工程师的工单")
    public PageResult<WorkOrderVO> queryAssignedWorkOrders(
            @ToolParam(description = "工单状态: PENDING(待处理), PROCESSING(处理中), COMPLETED(已完成), CLOSED(已关闭)") String status,
            @ToolParam(description = "页码，默认0") Integer page,
            @ToolParam(description = "每页数量，默认5") Integer size) {

        Long userId = currentUserId();
        int p = page != null ? page : 0;
        int s = size != null ? size : 5;
        Pageable pageable = PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "createdAt"));

        log.info("[AgentTool] queryAssignedWorkOrders: engineerId={}, status={}", userId, status);

        PageResult<WorkOrderVO> result = workOrderService.findAll(
                pageable,
                (status != null && !status.isEmpty()) ? status : null,
                null, null,
                null,             // creatorId
                userId,           // assigneeId = 当前工程师
                null,
                userId,
                currentRole(),
                null
        );

        log.info("[AgentTool] queryAssignedWorkOrders 返回 {} 条记录", result.getRecords().size());
        return result;
    }

    // ======================== 知识库相关工具 ========================

    @Tool(description = "搜索知识库中的文章。可根据关键词搜索标题和内容，可选按分类筛选(TECH/BIZ/FAQ/GUIDE)")
    public PageResult<KnowledgeArticleVO> searchKnowledge(
            @ToolParam(description = "搜索关键词") String keyword,
            @ToolParam(description = "文章分类: TECH(技术), BIZ(业务), FAQ(常见问题), GUIDE(操作指南)，不传则查全部") String category,
            @ToolParam(description = "页码，默认0") Integer page,
            @ToolParam(description = "每页数量，默认5") Integer size) {

        int p = page != null ? page : 0;
        int s = size != null ? size : 5;
        Pageable pageable = PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "createdAt"));

        log.info("[AgentTool] searchKnowledge: keyword={}, category={}", keyword, category);

        PageResult<KnowledgeArticleVO> result = knowledgeService.findPublished(
                pageable,
                (category != null && !category.isEmpty()) ? category : null,
                (keyword != null && !keyword.isEmpty()) ? keyword : null
        );

        log.info("[AgentTool] searchKnowledge 返回 {} 条记录", result.getRecords().size());
        return result;
    }

    // ======================== 通用工具 ========================

    @Tool(description = "获取工单状态的统计信息（各类状态数量），用于回答'最近工单情况如何'这类问题")
    public String getWorkOrderStats() {
        Long userId = currentUserId();
        log.info("[AgentTool] getWorkOrderStats: userId={}", userId);

        // 查询各状态的工单数
        Pageable pageable = PageRequest.of(0, 1);
        long pendingCount = workOrderService.findAll(pageable, "PENDING", null, null, userId, null, null, userId, currentRole(), null).getTotal();
        long processingCount = workOrderService.findAll(pageable, "PROCESSING", null, null, userId, null, null, userId, currentRole(), null).getTotal();
        long completedCount = workOrderService.findAll(pageable, "COMPLETED", null, null, userId, null, null, userId, currentRole(), null).getTotal();
        long totalCount = pendingCount + processingCount + completedCount;

        return String.format("""
                你的工单统计：
                - 总数：%d
                - 待处理：%d
                - 处理中：%d
                - 已完成：%d""", totalCount, pendingCount, processingCount, completedCount);
    }

    @Tool(description = "获取当前真实的日期和时间，用于回答'今天几号'、'现在几点'等问题")
    public String getCurrentDateTime() {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        String result = String.format("当前时间：%d年%d月%d日 %02d:%02d，星期%s",
                now.getYear(), now.getMonthValue(), now.getDayOfMonth(),
                now.getHour(), now.getMinute(),
                now.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.CHINESE));
        log.info("[AgentTool] getCurrentDateTime: {}", result);
        return result;
    }
}
