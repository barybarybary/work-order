package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.KnowledgeArticle;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知识库文章响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeArticleVO {

    private Long id;
    private String title;
    private String content;
    private String summary;
    private String category;
    private Long authorId;
    private String authorName;
    private String status;
    private Integer viewCount;
    private Integer likeCount;
    private Boolean likedByMe;
    private List<AttachmentVO> attachments;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static KnowledgeArticleVO fromEntity(KnowledgeArticle a) {
        KnowledgeArticleVO vo = new KnowledgeArticleVO();
        vo.setId(a.getId());
        vo.setTitle(a.getTitle());
        vo.setContent(a.getContent());
        vo.setSummary(a.getSummary());
        vo.setCategory(a.getCategory());
        vo.setAuthorId(a.getAuthorId());
        vo.setStatus(a.getStatus());
        vo.setViewCount(a.getViewCount());
        vo.setLikeCount(a.getLikeCount());
        vo.setCreatedAt(a.getCreatedAt());
        vo.setUpdatedAt(a.getUpdatedAt());
        return vo;
    }
}
