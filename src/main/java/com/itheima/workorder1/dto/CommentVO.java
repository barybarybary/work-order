package com.itheima.workorder1.dto;

import com.itheima.workorder1.entity.Comment;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 留言响应 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentVO {

    private Long id;
    private Long workOrderId;
    private Long userId;
    private String username;
    private String content;
    private LocalDateTime createdAt;

    public static CommentVO fromEntity(Comment c) {
        CommentVO vo = new CommentVO();
        vo.setId(c.getId());
        vo.setWorkOrderId(c.getWorkOrderId());
        vo.setUserId(c.getUserId());
        vo.setContent(c.getContent());
        vo.setCreatedAt(c.getCreatedAt());
        return vo;
    }
}
