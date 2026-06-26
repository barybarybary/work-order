package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.Notification;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 通知响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationVO {

    private Long id;
    private Long userId;
    private String title;
    private String content;
    private String type;
    private Boolean isRead;
    private Long relatedId;
    private LocalDateTime createdAt;

    public static NotificationVO fromEntity(Notification n) {
        NotificationVO vo = new NotificationVO();
        vo.setId(n.getId());
        vo.setUserId(n.getUserId());
        vo.setTitle(n.getTitle());
        vo.setContent(n.getContent());
        vo.setType(n.getType());
        vo.setIsRead(n.getIsRead());
        vo.setRelatedId(n.getRelatedId());
        vo.setCreatedAt(n.getCreatedAt());
        return vo;
    }
}
