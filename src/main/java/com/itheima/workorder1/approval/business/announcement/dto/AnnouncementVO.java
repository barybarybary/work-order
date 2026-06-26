package com.itheima.workorder1.approval.business.announcement.dto;

import com.itheima.workorder1.approval.business.announcement.entity.Announcement;
import com.itheima.workorder1.approval.dto.ApprovalInstanceVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor
public class AnnouncementVO {
    private Long id;
    private Long publisherId;
    private String publisherName;
    private String title;
    private String content;
    private String status;
    private Boolean isTop;
    private ApprovalInstanceVO approval;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AnnouncementVO fromEntity(Announcement a) {
        AnnouncementVO vo = new AnnouncementVO();
        vo.setId(a.getId()); vo.setPublisherId(a.getPublisherId());
        vo.setTitle(a.getTitle()); vo.setContent(a.getContent());
        vo.setStatus(a.getStatus()); vo.setIsTop(a.getIsTop());
        vo.setPublishedAt(a.getPublishedAt());
        vo.setCreatedAt(a.getCreatedAt()); vo.setUpdatedAt(a.getUpdatedAt());
        return vo;
    }
}
