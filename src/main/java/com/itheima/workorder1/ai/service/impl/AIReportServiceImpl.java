package com.itheima.workorder1.ai.service.impl;

import com.itheima.workorder1.ai.dto.ReportGenerateRequest;
import com.itheima.workorder1.ai.service.AIReportService;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.entity.WorkOrderReport;
import com.itheima.workorder1.repository.UserRepository;
import com.itheima.workorder1.repository.WorkOrderReportRepository;
import com.itheima.workorder1.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * AI 报表生成服务实现
 * <p>
 * 后端预取时间范围内的工单统计数据，注入 AI prompt，
 * 由 AI 生成自然语言报表并通过 SSE 流式返回。
 * AI 调用失败时不影响业务流程。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AIReportServiceImpl implements AIReportService {

    private final ChatClient chatClient;
    private final WorkOrderRepository workOrderRepository;
    private final UserRepository userRepository;
    private final WorkOrderReportRepository reportRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 周报文件存放目录 */
    private static final String REPORT_DIR = "D:/work-order-2/download";

    @Override
    public SseEmitter generateReport(ReportGenerateRequest request, Long userId, String role) {
        SseEmitter emitter = new SseEmitter(300_000L);

        CompletableFuture.runAsync(() -> {
            try {
                // 1. 解析时间范围
                LocalDate start = parseDate(request.getStartDate(), LocalDate.now().with(java.time.DayOfWeek.MONDAY));
                LocalDate end = parseDate(request.getEndDate(), LocalDate.now());
                String scope = request.getScope() != null ? request.getScope().toUpperCase() : "ALL";

                LocalDateTime startDt = start.atStartOfDay();
                LocalDateTime endDt = end.plusDays(1).atStartOfDay(); // inclusive end

                log.info("[AI 周报] userId={}, scope={}, start={}, end={}", userId, scope, start, end);

                // 2. 预取数据
                String dataContext = fetchReportData(startDt, endDt, scope, userId);

                // 3. 构建 prompt
                String systemPrompt = buildSystemPrompt(start, end, scope);
                String userPrompt = dataContext;

                // 4. SSE 流式调用 AI
                StringBuilder fullReport = new StringBuilder();

                emitter.send(SseEmitter.event().name("start").data("正在生成报表..."));

                chatClient.prompt()
                        .system(systemPrompt)
                        .user(userPrompt)
                        .stream()
                        .content()
                        .doOnNext(chunk -> {
                            try {
                                emitter.send(SseEmitter.event().name("chunk").data(chunk));
                                fullReport.append(chunk);
                            } catch (IOException e) {
                                throw new RuntimeException("SSE 发送失败", e);
                            }
                        })
                        .doOnComplete(() -> {
                            try {
                                // 兜底格式化：确保 Markdown 段落/标题有空行分隔
                                String content = normalizeMarkdown(fullReport.toString());
                                String title = extractTitle(content);
                                Path filePath = saveReportToFile(content, start, end);
                                log.info("[AI 周报] 文件已保存: {}", filePath.toAbsolutePath());

                                // 持久化报表：存库
                                WorkOrderReport report = WorkOrderReport.builder()
                                        .title(title)
                                        .content(content)
                                        .startDate(start)
                                        .endDate(end)
                                        .scope(scope)
                                        .creatorId(userId)
                                        .build();
                                WorkOrderReport saved = reportRepository.save(report);
                                log.info("[AI 周报] 已存库, id={}, title={}", saved.getId(), title);

                                emitter.send(SseEmitter.event()
                                        .name("done")
                                        .data("{\"length\":" + content.length() + ",\"reportId\":" + saved.getId() + ",\"filePath\":\"" + filePath.toString().replace("\\", "/") + "\"}"));
                            } catch (IOException ignored) {}
                            emitter.complete();
                            log.info("[AI 周报] 完成, length={}", fullReport.length());
                        })
                        .doOnError(error -> {
                            log.error("[AI 周报] 出错: {}", error.getMessage());
                            try {
                                emitter.send(SseEmitter.event().name("error").data("报表生成失败，请稍后重试"));
                            } catch (IOException ignored) {}
                            emitter.complete();
                        })
                        .blockLast();

            } catch (Exception e) {
                log.error("[AI 周报] 异常: {}", e.getMessage());
                try {
                    emitter.send(SseEmitter.event().name("error").data("服务暂时不可用，请稍后重试"));
                } catch (IOException ignored) {}
                emitter.complete();
            }
        });

        emitter.onCompletion(() -> log.debug("[AI 周报] SSE completed"));
        emitter.onTimeout(() -> log.warn("[AI 周报] SSE timeout"));

        return emitter;
    }

    // ======================== 数据预取 ========================

    /**
     * 查询时间范围内的工单统计，格式化为 AI 可读的文本
     */
    private String fetchReportData(LocalDateTime start, LocalDateTime end, String scope, Long userId) {
        StringBuilder sb = new StringBuilder();

        // 工单概况
        long total = workOrderRepository.countByCreatedAtBetween(start, end);
        long pending = workOrderRepository.countByStatusAndCreatedAtBetween("PENDING", start, end);
        long processing = workOrderRepository.countByStatusAndCreatedAtBetween("PROCESSING", start, end);
        long completed = workOrderRepository.countByStatusAndCreatedAtBetween("COMPLETED", start, end);
        long closed = workOrderRepository.countByStatusAndCreatedAtBetween("CLOSED", start, end);
        Double avgTime = workOrderRepository.avgProcessingTimeBetween(start, end);

        sb.append("## 工单概况\n");
        sb.append("- 时间段内新增：").append(total).append(" 个\n");
        sb.append("- 待处理：").append(pending).append(" 个\n");
        sb.append("- 处理中：").append(processing).append(" 个\n");
        sb.append("- 已完成：").append(completed).append(" 个\n");
        sb.append("- 已关闭：").append(closed).append(" 个\n");
        sb.append("- 平均处理时长：").append(Math.round(avgTime != null ? avgTime : 0)).append(" 分钟\n\n");

        // 类型分布
        List<Object[]> typeStats = workOrderRepository.countGroupByTypeBetween(start, end);
        if (!typeStats.isEmpty()) {
            sb.append("## 工单类型分布\n");
            for (Object[] row : typeStats) {
                String type = row[0] != null ? row[0].toString() : "未分类";
                long count = ((Number) row[1]).longValue();
                sb.append("- ").append(type).append("：").append(count)
                        .append(" 个（").append(String.format("%.1f", 100.0 * count / Math.max(total, 1))).append("%）\n");
            }
            sb.append("\n");
        }

        // 优先级分布
        List<Object[]> priorityStats = workOrderRepository.countGroupByPriorityBetween(start, end);
        if (!priorityStats.isEmpty()) {
            sb.append("## 优先级分布\n");
            for (Object[] row : priorityStats) {
                String p = row[0] != null ? row[0].toString() : "未知";
                long count = ((Number) row[1]).longValue();
                String label = switch (p) {
                    case "URGENT" -> "紧急";
                    case "HIGH" -> "高";
                    case "MEDIUM" -> "中";
                    case "LOW" -> "低";
                    default -> p;
                };
                sb.append("- ").append(label).append("：").append(count).append(" 个\n");
            }
            sb.append("\n");
        }

        // 每日趋势
        List<Object[]> trends = workOrderRepository.dailyTrendBetween(start, end);
        if (!trends.isEmpty()) {
            sb.append("## 每日新增趋势\n");
            for (Object[] row : trends) {
                String date = row[0].toString();
                long count = ((Number) row[1]).longValue();
                sb.append("- ").append(date).append("：").append(count).append(" 个\n");
            }
            sb.append("\n");
        }

        // 工程师排行榜
        List<Object[]> ranking = workOrderRepository.engineerRankingBetween(start, end);
        if (!ranking.isEmpty()) {
            sb.append("## 工程师处理排行（按完成数降序）\n");
            int rank = 1;
            for (Object[] row : ranking) {
                Long engineerId = row[0] != null ? ((Number) row[0]).longValue() : null;
                long done = ((Number) row[1]).longValue();
                double avgRating = row[2] != null ? ((Number) row[2]).doubleValue() : 0;
                String name = "未知";
                if (engineerId != null) {
                    name = userRepository.findById(engineerId).map(User::getUsername).orElse("未知");
                }
                sb.append(rank).append(". ").append(name)
                        .append(" - 完成 ").append(done).append(" 单")
                        .append(" - 均分 ").append(String.format("%.1f", avgRating)).append("\n");
                rank++;
            }
            sb.append("\n");
        }

        // 个人维度（PERSONAL scope）
        if ("PERSONAL".equals(scope)) {
            long myTotal = workOrderRepository.countByCreatorIdAndCreatedAtBetween(userId, start, end);
            long myCompleted = workOrderRepository.countByCreatorIdAndStatusAndCreatedAtBetween(userId, "COMPLETED", start, end);
            long myPending = workOrderRepository.countByCreatorIdAndStatusAndCreatedAtBetween(userId, "PENDING", start, end);

            long myProcessed = workOrderRepository.countByAssigneeIdAndStatusAndCreatedAtBetween(userId, "COMPLETED", start, end);
            long myProcessing = workOrderRepository.countByAssigneeIdAndStatusAndCreatedAtBetween(userId, "PROCESSING", start, end);

            sb.append("## 个人数据\n");
            sb.append("- 我创建的工单：").append(myTotal).append(" 个（已完成 ").append(myCompleted).append("，待处理 ").append(myPending).append("）\n");
            sb.append("- 我处理的工单：已完成 ").append(myProcessed).append("，处理中 ").append(myProcessing).append("\n\n");
        }

        sb.append("请基于以上真实数据生成报表。");
        return sb.toString();
    }

    // ======================== Prompt 构建 ========================

    /**
     * 构建报表生成的系统提示
     */
    private String buildSystemPrompt(LocalDate start, LocalDate end, String scope) {
        String rangeLabel;
        if ("PERSONAL".equals(scope)) {
            rangeLabel = "个人工单报告";
        } else if ("DEPARTMENT".equals(scope)) {
            rangeLabel = "部门工单报告";
        } else {
            rangeLabel = "全公司工单报告";
        }

        long days = start.until(end).getDays() + 1;
        String periodLabel = days <= 1 ? "日报" : days <= 7 ? "周报" : "月报";

        return String.format("""
                你是一个企业 IT 服务台的数据分析师。请根据提供的统计数据生成一份专业的工单%s（%s）。

                ## 时间范围
                %s 至 %s（共 %d 天）

                ## 报告要求
                1. 用自然语言总结这段时间的工单处理情况，数据用**加粗**突出
                2. 分析工单类型的分布特点，指出与日常相比的异常变化
                3. 评估工程师团队的工作效率和负载情况
                4. 如果发现值得关注的问题（如某类型激增、某人负载过高、积压增长），单独指出
                5. 给出 1-2 条可行的改进建议
                6. 语气专业但不生硬，用中文表达
                7. 报告末尾附上"📊 数据由 AI 自动生成，仅供参考"

                ## 格式要求（严格遵守，必须按如下模板输出）

                **输出模板（必须以此结构输出，标题前后各空一行，段落间空一行）：**

                # {periodLabel}标题

                ## 一、总体概况

                本周...（正文段落，数据用**加粗**）

                | 指标 | 数值 |
                |------|------|
                | 新增工单 | **N** |

                ## 二、工单类型与优先级分析

                1. 第一点分析...
                2. 第二点分析...

                ## 三、工程师团队效率与负载

                - 要点一...
                - 要点二...

                ## 四、重点关注问题

                （正文段落）

                ## 五、改进建议

                1. 建议一...
                2. 建议二...

                📊 数据由 AI 自动生成，仅供参考

                **关键规则：**
                - 每个 ## 标题上一行必须是空行
                - 每个段落之间必须隔一个空行
                - 表格上下各有一个空行
                - 一级标题 # 后面跟一个空格再写标题文字
                - 禁止标题紧跟前一段文字结尾，禁止连续文字没有空行
                """,
                periodLabel, rangeLabel,
                start.format(DATE_FMT), end.format(DATE_FMT), days);
    }

    /**
     * 兜底格式化：修正 AI 输出的 Markdown 段落间距
     */
    private String normalizeMarkdown(String md) {
        if (md == null || md.isBlank()) return md;

        // 1. 标题前补空行
        md = md.replaceAll("([^\\n])\\n(#{1,2}\\s)", "$1\n\n$2");

        // 2. 标题后补空行
        md = md.replaceAll("(#{1,2}\\s[^\\n]+)\\n([^#\\n])", "$1\n\n$2");

        // 3. 表格前后补空行
        md = md.replaceAll("([^|\\n])\\n(\\|)", "$1\n\n$2");
        md = md.replaceAll("(\\|[^\\n]+)\\n([^|\\n])", "$1\n\n$2");

        // 4. 表格内部去空行：两行都是 | 开头时，中间不能有空行（否则表格断裂）
        md = md.replaceAll("(\\|[^\\n]+)\\n\\n(\\|)", "$1\n$2");

        // 5. 清理加粗标记内多余空格：** 123 ** → **123**
        md = md.replaceAll("\\*\\*\\s+([^*]+?)\\s+\\*\\*", "**$1**");

        // 6. 合并多余空行（3个及以上 → 2个）
        md = md.replaceAll("\\n{3,}", "\n\n");

        // 7. 清除行尾空格
        md = md.replaceAll("[ \\t]+\\n", "\n");

        return md;
    }

    /**
     * 从 Markdown 正文中提取标题（取第一个 # 行，去掉 # 和首尾空格）
     */
    private String extractTitle(String content) {
        if (content == null || content.isBlank()) return "未命名报表";
        for (String line : content.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("# ")) {
                return trimmed.substring(2).trim();
            }
            if (trimmed.startsWith("#") && !trimmed.startsWith("##")) {
                return trimmed.substring(1).trim();
            }
        }
        return "未命名报表";
    }

    /**
     * 将报表内容写入 D:/work-order-2/download/ 目录
     * 文件名格式：周报_2026-07-20_2026-07-22.md
     */
    private Path saveReportToFile(String content, LocalDate start, LocalDate end) throws IOException {
        Path dir = Paths.get(REPORT_DIR);
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
        String filename = String.format("周报_%s_%s.md", start.format(DATE_FMT), end.format(DATE_FMT));
        Path filePath = dir.resolve(filename);
        Files.writeString(filePath, content, StandardCharsets.UTF_8);
        return filePath;
    }

    /**
     * 解析日期字符串，失败时返回默认值
     */
    private LocalDate parseDate(String dateStr, LocalDate defaultDate) {
        if (dateStr == null || dateStr.isBlank()) return defaultDate;
        try {
            return LocalDate.parse(dateStr, DATE_FMT);
        } catch (Exception e) {
            log.warn("[AI 周报] 日期解析失败: {}, 使用默认值: {}", dateStr, defaultDate);
            return defaultDate;
        }
    }
}
