package com.itheima.workorder1.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 数据看板响应 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardVO {

    /** 工单总数 */
    private Long totalOrders;

    /** 今日新增 */
    private Long todayOrders;

    /** 待处理数 */
    private Long pendingCount;

    /** 处理中数 */
    private Long processingCount;

    /** 已完成数 */
    private Long completedCount;

    /** 已关闭数 */
    private Long closedCount;

    /** 按优先级统计 */
    private Map<String, Long> priorityStats;

    /** 按类型统计 */
    private Map<String, Long> typeStats;

    /** 近7天每日工单趋势 */
    private List<DailyTrend> dailyTrend;

    // ---- 工程师专属 ----
    /** 我的处理数 */
    private Long myProcessingCount;

    /** 我的已完成数 */
    private Long myCompletedCount;

    /** 我的平均评分 */
    private Double myAvgRating;

    // ---- 员工专属 ----
    /** 我的工单数 */
    private Long myOrderCount;

    /** 我的待评价数 */
    private Long myUnratedCount;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DailyTrend {
        private String date;
        private Long count;
    }
}
