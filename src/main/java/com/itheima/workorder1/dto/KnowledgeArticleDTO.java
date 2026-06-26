package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识库文章创建/更新请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeArticleDTO {

    @NotBlank(message = "文章标题不能为空")
    @Size(max = 200, message = "标题长度不能超过200个字符")
    private String title;

    @NotBlank(message = "文章内容不能为空")
    private String content;

    @Size(max = 500, message = "摘要长度不能超过500个字符")
    private String summary;

    /** 分类: TECH / BIZ / FAQ / GUIDE */
    private String category;

    /** 状态: DRAFT / PUBLISHED / ARCHIVED */
    private String status;
}
