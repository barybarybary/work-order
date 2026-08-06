package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.WorkOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 工单 Repository
 */
@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long>, JpaSpecificationExecutor<WorkOrder> {

    /** 根据工单编号查询 */
    Optional<WorkOrder> findByOrderNo(String orderNo);

    /** 根据创建人 ID 分页查询 */
    Page<WorkOrder> findByCreatorId(Long creatorId, Pageable pageable);

    /** 根据处理人 ID 分页查询 */
    Page<WorkOrder> findByAssigneeId(Long assigneeId, Pageable pageable);

    /** 根据状态分页查询 */
    Page<WorkOrder> findByStatus(String status, Pageable pageable);

    /** 根据状态和处理人 ID 分页查询 */
    Page<WorkOrder> findByStatusAndAssigneeId(String status, Long assigneeId, Pageable pageable);

    // ==================== 看板聚合查询 ====================

    /** 总数 */
    @Query("SELECT COUNT(w) FROM WorkOrder w")
    long countAll();

    /** 今日新增 */
    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.createdAt >= :todayStart")
    long countByCreatedAtAfter(@Param("todayStart") LocalDateTime todayStart);

    /** 按状态统计 */
    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.status = :status")
    long countByStatus(@Param("status") String status);

    /** 按优先级分组统计 */
    @Query("SELECT w.priority, COUNT(w) FROM WorkOrder w WHERE w.priority IS NOT NULL GROUP BY w.priority")
    List<Object[]> countGroupByPriority();

    /** 按类型分组统计 */
    @Query("SELECT w.type, COUNT(w) FROM WorkOrder w WHERE w.type IS NOT NULL GROUP BY w.type")
    List<Object[]> countGroupByType();

    /** 近7天每日趋势（MySQL DATE 函数） */
    @Query("SELECT FUNCTION('DATE', w.createdAt) AS dt, COUNT(w) FROM WorkOrder w " +
            "WHERE w.createdAt >= :start GROUP BY FUNCTION('DATE', w.createdAt) ORDER BY dt")
    List<Object[]> dailyTrend(@Param("start") LocalDateTime start);

    // ==================== 用户/工程师专属统计 ====================

    /** 我的工单数 */
    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.creatorId = :userId")
    long countByCreatorId(@Param("userId") Long userId);

    /** 我的待评价数 */
    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.creatorId = :userId AND w.status = 'COMPLETED' AND w.rating IS NULL")
    long countUnratedByCreatorId(@Param("userId") Long userId);

    /** 工程师处理中数 */
    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.assigneeId = :userId AND w.status = 'PROCESSING'")
    long countProcessingByAssigneeId(@Param("userId") Long userId);

    /** 工程师已完成数 */
    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.assigneeId = :userId AND w.status = 'COMPLETED'")
    long countCompletedByAssigneeId(@Param("userId") Long userId);

    /** 工程师平均评分 */
    @Query("SELECT AVG(w.rating) FROM WorkOrder w WHERE w.assigneeId = :userId AND w.rating IS NOT NULL")
    Double avgRatingByAssigneeId(@Param("userId") Long userId);

    // ==================== AI 报表聚合查询 ====================

    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.createdAt >= :start AND w.createdAt < :end")
    long countByCreatedAtBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.status = :status AND w.createdAt >= :start AND w.createdAt < :end")
    long countByStatusAndCreatedAtBetween(@Param("status") String status, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(AVG(TIMESTAMPDIFF(MINUTE, w.createdAt, w.completedAt)), 0) FROM WorkOrder w WHERE w.status = 'COMPLETED' AND w.completedAt >= :start AND w.completedAt < :end")
    Double avgProcessingTimeBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT w.type, COUNT(w) FROM WorkOrder w WHERE w.type IS NOT NULL AND w.createdAt >= :start AND w.createdAt < :end GROUP BY w.type")
    List<Object[]> countGroupByTypeBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT w.priority, COUNT(w) FROM WorkOrder w WHERE w.priority IS NOT NULL AND w.createdAt >= :start AND w.createdAt < :end GROUP BY w.priority")
    List<Object[]> countGroupByPriorityBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT FUNCTION('DATE', w.createdAt) AS dt, COUNT(w) FROM WorkOrder w " +
            "WHERE w.createdAt >= :start AND w.createdAt < :end " +
            "GROUP BY FUNCTION('DATE', w.createdAt) ORDER BY dt")
    List<Object[]> dailyTrendBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT w.assigneeId, COUNT(w), COALESCE(AVG(w.rating), 0) FROM WorkOrder w WHERE w.status = 'COMPLETED' AND w.assigneeId IS NOT NULL AND w.completedAt >= :start AND w.completedAt < :end GROUP BY w.assigneeId ORDER BY COUNT(w) DESC")
    List<Object[]> engineerRankingBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.creatorId = :userId AND w.createdAt >= :start AND w.createdAt < :end")
    long countByCreatorIdAndCreatedAtBetween(@Param("userId") Long userId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.creatorId = :userId AND w.status = :status AND w.createdAt >= :start AND w.createdAt < :end")
    long countByCreatorIdAndStatusAndCreatedAtBetween(@Param("userId") Long userId, @Param("status") String status, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(w) FROM WorkOrder w WHERE w.assigneeId = :userId AND w.status = :status AND w.createdAt >= :start AND w.createdAt < :end")
    long countByAssigneeIdAndStatusAndCreatedAtBetween(@Param("userId") Long userId, @Param("status") String status, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
