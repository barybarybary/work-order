package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.WorkOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 工单响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkOrderVO {

    private Long id;
    private String orderNo;
    private String title;
    private String content;
    private String status;
    private String priority;
    private String type;
    private Long creatorId;
    private String creatorName;
    private Long assigneeId;
    private String assigneeName;
    private String resolution;
    private Integer rating;
    private String ratingComment;
    private LocalDateTime ratedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 留言列表（详情接口使用） */
    private List<CommentVO> comments;

    /** 流转记录列表（详情接口使用） */
    private List<WorkOrderHistoryVO> histories;

    /** 附件列表（详情接口使用） */
    private List<AttachmentVO> attachments;

    /**
     * Entity → VO（基础字段）
     */
    public static WorkOrderVO fromEntity(WorkOrder order) {
        WorkOrderVO vo = new WorkOrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setTitle(order.getTitle());
        vo.setContent(order.getContent());
        vo.setStatus(order.getStatus());
        vo.setPriority(order.getPriority());
        vo.setType(order.getType());
        vo.setCreatorId(order.getCreatorId());
        vo.setAssigneeId(order.getAssigneeId());
        vo.setResolution(order.getResolution());
        vo.setRating(order.getRating());
        vo.setRatingComment(order.getRatingComment());
        vo.setRatedAt(order.getRatedAt());
        vo.setCompletedAt(order.getCompletedAt());
        vo.setCreatedAt(order.getCreatedAt());
        vo.setUpdatedAt(order.getUpdatedAt());
        return vo;
    }
}
