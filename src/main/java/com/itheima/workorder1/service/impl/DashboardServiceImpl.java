package com.itheima.workorder1.service.impl;

import com.itheima.workorder1.dto.DashboardVO;
import com.itheima.workorder1.repository.WorkOrderRepository;
import com.itheima.workorder1.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据看板 Service 实现 — 全部使用数据库聚合查询，零内存过滤
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final WorkOrderRepository workOrderRepository;

    @Override
    public DashboardVO getDashboard(String role, Long userId) {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();

        // === 公共统计（全部走数据库聚合） ===
        DashboardVO vo = DashboardVO.builder()
                .totalOrders(workOrderRepository.countAll())
                .todayOrders(workOrderRepository.countByCreatedAtAfter(todayStart))
                .pendingCount(workOrderRepository.countByStatus("PENDING"))
                .processingCount(workOrderRepository.countByStatus("PROCESSING"))
                .completedCount(workOrderRepository.countByStatus("COMPLETED"))
                .closedCount(workOrderRepository.countByStatus("CLOSED"))
                .build();

        // 优先级分布
        vo.setPriorityStats(workOrderRepository.countGroupByPriority().stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (Long) row[1],
                        (a, b) -> a, LinkedHashMap::new)));

        // 类型分布
        vo.setTypeStats(workOrderRepository.countGroupByType().stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (Long) row[1],
                        (a, b) -> a, LinkedHashMap::new)));

        // 近7天趋势（MySQL DATE() 返回 yyyy-MM-dd，统一转 MM-dd 给前端）
        LocalDateTime sevenDaysAgo = LocalDate.now().minusDays(6).atStartOfDay();
        List<Object[]> trendRows = workOrderRepository.dailyTrend(sevenDaysAgo);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        Map<String, Long> trendMap = trendRows.stream()
                .collect(Collectors.toMap(
                        row -> {
                            String raw = row[0].toString(); // MySQL DATE: "2026-06-12"
                            String[] parts = raw.split("-");
                            return parts.length == 3 ? parts[1] + "-" + parts[2] : raw;
                        },
                        row -> ((Number) row[1]).longValue()));
        List<DashboardVO.DailyTrend> trends = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String date = LocalDate.now().minusDays(i).format(fmt);
            trends.add(new DashboardVO.DailyTrend(date, trendMap.getOrDefault(date, 0L)));
        }
        vo.setDailyTrend(trends);

        // === 角色专属统计 ===
        if ("ENGINEER".equals(role) || "ADMIN".equals(role)) {
            vo.setMyProcessingCount(workOrderRepository.countProcessingByAssigneeId(userId));
            vo.setMyCompletedCount(workOrderRepository.countCompletedByAssigneeId(userId));
            Double avg = workOrderRepository.avgRatingByAssigneeId(userId);
            vo.setMyAvgRating(avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0);
        }

        if ("USER".equals(role)) {
            vo.setMyOrderCount(workOrderRepository.countByCreatorId(userId));
            vo.setMyUnratedCount(workOrderRepository.countUnratedByCreatorId(userId));
        }

        return vo;
    }
}
